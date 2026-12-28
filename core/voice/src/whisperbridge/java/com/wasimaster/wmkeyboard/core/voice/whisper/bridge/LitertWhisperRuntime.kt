package com.wasimaster.wmkeyboard.core.voice.whisper.bridge

import com.google.ai.edge.litert.Accelerator
import com.google.ai.edge.litert.CompiledModel
import com.google.ai.edge.litert.Environment
import com.google.ai.edge.litert.TensorBuffer
import com.wasimaster.wmkeyboard.core.debug.DebugLog
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperException
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperMel
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperRuntime
import com.wasimaster.wmkeyboard.voice.R
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.util.concurrent.locks.ReentrantLock
import org.tensorflow.lite.Interpreter

/**
 * The half of offline Whisper that touches LiteRT, and nothing else: the
 * DocWolle `.tflite` graphs run the whole autoregressive decode internally,
 * so this feeds the `[1, nMel, 3000]` log-mel spectrogram, reads back the
 * `sequences` token ids and detokenizes. Reached only by reflection (see
 * `WhisperModule.BRIDGE_CLASS`), because on Play it ships in the on-demand
 * `:feature:litert` split and the base APK has no LiteRT import.
 *
 * Interpreter init memory-maps the model and is slow, so one interpreter and
 * one parsed vocab are cached and rebuilt only when the file paths change.
 *
 * Three graph shapes exist and the signature keys tell them apart: the plain
 * multilingual graphs auto-detect the language and offer transcribe/translate;
 * the grouped `TOP_WORLD`/`EUROPEAN_UNION` graphs add `serving_transcribe_lang`,
 * which takes a scalar `lang_token` so the caller forces one language; and the
 * single-language and `.en` graphs expose just `serving_default`.
 *
 * **No decoder prefix can be supplied.** Whisper itself takes an initial prompt,
 * a piece of text prepended to the decoder as `<|startofprev|>` tokens to bias
 * spelling and vocabulary, and Whisper's own language forcing works the same way.
 * Neither is reachable here: each of these graphs was exported with its whole
 * `generate()` call traced inside, `forced_decoder_ids` and all, and the exported
 * signature takes only `input_features` (plus `lang_token` where present). The
 * grouped graphs make this concrete — the language input selects between one
 * traced branch per language, so even a token they were not built with does
 * nothing. A prompt, or forcing a language no branch covers, needs graphs that
 * expose the encoder and the decoder as separate signatures and an autoregressive
 * loop written on this side; the published conversions do not.
 *
 * The NPU builds of Whisper Tiny ([transcribeNpu]) are another shape: an
 * `encode` and a `decode` signature on LiteRT's CompiledModel, the decoding
 * loop written here, so they do take a forced language.
 *
 * Public with a public no-arg constructor, both for `newInstance()`.
 */
class LitertWhisperRuntime : WhisperRuntime {

    private companion object {
        const val SIG_TRANSCRIBE = "serving_transcribe"
        const val SIG_TRANSCRIBE_LANG = "serving_transcribe_lang"
        const val SIG_TRANSLATE = "serving_translate"
        const val SIG_DEFAULT = "serving_default"
        const val INPUT_NAME = "input_features"
        const val INPUT_LANG = "lang_token"
        const val OUTPUT_NAME = "sequences"

        // The NPU builds' signatures and tensor names (litert-community/whisper-tiny).
        const val NPU_ENCODE = "encode"
        const val NPU_DECODE = "decode"
        const val NPU_MEL = "args_0"
        const val NPU_FEATURES = "args_0"
        const val NPU_TOKENS = "args_1"
        const val NPU_MASK = "args_2"
        const val NPU_OUTPUT = "output_0"

        /** A masked-out position in the decoder's additive attention mask (Google's sample uses the same). */
        const val MASKED = -0.7f * Float.MAX_VALUE

        // Multilingual Whisper's special tokens, from end-of-transcript.
        const val SOT_OFFSET = 1
        const val FIRST_LANGUAGE_OFFSET = 2
        const val TRANSLATE_OFFSET = 101
        const val TRANSCRIBE_OFFSET = 102
        const val NO_TIMESTAMPS_OFFSET = 106
    }

    /** An NPU build loaded on CompiledModel, with its buffers and the sizes read from it. */
    private class NpuGraph(
        val environment: Environment,
        val model: CompiledModel,
        val mel: TensorBuffer,
        val features: TensorBuffer,
        val tokens: TensorBuffer,
        val mask: TensorBuffer,
        val logits: TensorBuffer,
        val melValues: Int,
        val positions: Int,
        val vocabulary: Int,
    ) {
        fun close() {
            for (buffer in listOf(mel, features, tokens, mask, logits)) runCatching { buffer.close() }
            runCatching { model.close() }
            runCatching { environment.close() }
        }
    }

    private var npu: NpuGraph? = null
    private var loadedNpuPath: String? = null

    private val lock = ReentrantLock()
    private var interpreter: Interpreter? = null
    private var loadedModelPath: String? = null
    private var loadedVocabPath: String? = null

    /**
     * The NPU build on CompiledModel, loaded once and kept until another file
     * or [release]. The causal mask never changes, so it is written here.
     * Loading it lets the CPU graph go: one Whisper in memory at a time.
     */
    private fun obtainNpu(file: File, dispatchDir: File): NpuGraph {
        npu?.let { if (loadedNpuPath == file.path) return it }
        releaseNpuLocked()
        releaseLocked()
        val environment = Environment.create(mapOf(Environment.Option.DispatchLibraryDir to dispatchDir.path))
        val model = try {
            CompiledModel.create(file.path, CompiledModel.Options(Accelerator.NPU, Accelerator.CPU), environment)
        } catch (t: Throwable) {
            environment.close()
            throw t
        }
        try {
            fun elements(name: String, signature: String, input: Boolean): Int {
                val type = if (input) model.getInputTensorType(name, signature) else model.getOutputTensorType(name, signature)
                return checkNotNull(type.layout) { "$name has no shape" }.dimensions.fold(1, Int::times)
            }
            val positions = elements(NPU_TOKENS, NPU_DECODE, input = true)
            val logits = elements(NPU_OUTPUT, NPU_DECODE, input = false)
            val graph = NpuGraph(
                environment = environment,
                model = model,
                mel = model.createInputBuffer(NPU_MEL, NPU_ENCODE),
                features = model.createOutputBuffer(NPU_OUTPUT, NPU_ENCODE),
                tokens = model.createInputBuffer(NPU_TOKENS, NPU_DECODE),
                mask = model.createInputBuffer(NPU_MASK, NPU_DECODE),
                logits = model.createOutputBuffer(NPU_OUTPUT, NPU_DECODE),
                melValues = elements(NPU_MEL, NPU_ENCODE, input = true),
                positions = positions,
                vocabulary = logits / positions,
            )
            val mask = FloatArray(positions * positions) { MASKED }
            for (row in 0 until positions) for (column in 0..row) mask[row * positions + column] = 0f
            graph.mask.writeFloat(mask)
            npu = graph
            loadedNpuPath = file.path
            return graph
        } catch (t: Throwable) {
            runCatching { model.close() }
            environment.close()
            throw t
        }
    }

    private fun releaseNpuLocked() {
        npu?.close()
        npu = null
        loadedNpuPath = null
    }

    /** Frees the cached interpreter. Non-blocking, so IME trim-memory never waits. */
    override fun loadedModel(): File? = (loadedNpuPath ?: loadedModelPath)?.let(::File)

    override fun release() {
        if (!lock.tryLock()) return
        try {
            releaseLocked()
            releaseNpuLocked()
        } finally {
            lock.unlock()
        }
    }

    /**
     * Fails a model whose spectrogram input has a different band count from the
     * filterbank shipped beside it. Whisper switched from 80 bands to 128 at
     * large-v3, so a model paired with the wrong vocab binary would otherwise
     * happily consume wrong-shaped features and decode confident nonsense
     * instead of erroring.
     */
    private fun requireMelBins(itp: Interpreter, filterBins: Int) {
        // A grouped graph's tensor 0 is the scalar lang_token, whose shape has no
        // mel axis at all — nothing to check there.
        val bins = runCatching { itp.getInputTensor(0)?.shape() }.getOrNull()
            ?.takeIf { it.size >= 3 }?.get(1)
            ?: return
        if (bins > 0 && bins != filterBins) {
            releaseLocked()
            throw WhisperException(R.string.core_voice_whisper_mel_bins_error, bins.toString())
        }
    }

    /**
     * Translating always wins over forcing a language — the translate task
     * detects the source itself, and no graph offers both at once.
     */
    private fun pickSignature(itp: Interpreter, translate: Boolean, forceLang: Boolean): String? {
        val keys = runCatching { itp.signatureKeys }.getOrNull()?.toSet() ?: return null
        if (keys.isEmpty()) return null
        return when {
            translate && SIG_TRANSLATE in keys -> SIG_TRANSLATE
            forceLang && SIG_TRANSCRIBE_LANG in keys -> SIG_TRANSCRIBE_LANG
            SIG_TRANSCRIBE in keys -> SIG_TRANSCRIBE
            SIG_DEFAULT in keys -> SIG_DEFAULT
            else -> keys.first()
        }
    }

    /** The `lang_token` scalar as a raw 4-byte buffer, which fits its `()` int32 spec. */
    private fun scalarInt(value: Int): ByteBuffer =
        ByteBuffer.allocateDirect(Int.SIZE_BYTES).order(ByteOrder.nativeOrder()).apply {
            putInt(value)
            rewind()
        }

    private fun obtainInterpreter(modelFile: File): Interpreter {
        interpreter?.let { if (loadedModelPath == modelFile.path) return it }
        releaseLocked()
        releaseNpuLocked()
        val buffer = FileInputStream(modelFile).use { fis ->
            fis.channel.map(FileChannel.MapMode.READ_ONLY, 0, fis.channel.size())
        }
        val options = Interpreter.Options().apply {
            numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        }
        return Interpreter(buffer, options).also {
            interpreter = it
            loadedModelPath = modelFile.path
        }
    }

    private fun releaseLocked() {
        runCatching { interpreter?.close() }
        interpreter = null
        loadedModelPath = null
    }
}
