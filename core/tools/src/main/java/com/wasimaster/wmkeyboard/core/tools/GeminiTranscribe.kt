package com.wasimaster.wmkeyboard.core.tools

import com.wasimaster.wmkeyboard.core.endpoints.ServiceEndpoint
import com.wasimaster.wmkeyboard.core.endpoints.ServiceEndpoints
import com.wasimaster.wmkeyboard.core.net.InternetGate
import com.wasimaster.wmkeyboard.core.netlog.NetCall
import com.wasimaster.wmkeyboard.core.netlog.NetLog
import com.wasimaster.wmkeyboard.core.netlog.NetSource
import com.wasimaster.wmkeyboard.core.voice.OpusEncoder
import com.wasimaster.wmkeyboard.core.voice.WavEncoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Google's Gemini 3.5 Transcribe, the voice list's Gemini row: the speech
 * model behind the kind of dictation Gboard calls Rambler, reached through
 * the public Gemini API with the user's own key.
 *
 * Two ways in, picked by the row's model:
 *
 * - [MODEL], a whole clip at a time: `POST /v1beta/interactions` with the
 *   clip inline, after the user stops or pauses. Cheaper, and the default.
 * - [LIVE_MODEL], the Live API over a WebSocket ([LiveSession]): the clip
 *   is streamed while it is said and the words come back as they are heard.
 *
 * [Request.smart] is the API's smart transcription: filler words, stutters
 * and false starts go, a correction said aloud ("Tuesday, no, Wednesday")
 * keeps only the correction, and numbers, dates and lists are written the
 * way they are read. With [Request.sourceText] the model also takes the
 * phrase as an edit of that text ("make it more formal", "delete the last
 * sentence"), and what comes back is the whole text after the edit, which
 * the caller swaps in for the old. Off, the words come back verbatim.
 *
 * Blocking; call on an IO dispatcher.
 */
object GeminiTranscribe {

    const val MODEL = "gemini-3.5-transcribe"
    const val LIVE_MODEL = "gemini-3.5-transcribe-live"

    /** The API takes 1,000 words to listen for, and reads the first hundred or so best. */
    const val MAX_VOCABULARY = 100

    /**
     * The longest [Request.sourceText] sent, in characters. The API's limit
     * is 64 KiB; four bytes a character at worst keeps well inside it.
     */
    const val MAX_SOURCE_CHARS = 16_000

    private const val SAMPLE_RATE = 16_000
    private const val INTERACTIONS = "/v1beta/interactions"

    /**
     * What a clip is transcribed with. [languages] are BCP-47 tags (`bn-BD`);
     * empty lets the model tell the language itself, which it also does
     * mid-sentence. [vocabulary] is the words to listen for, the user's first.
     */
    data class Request(
        val languages: List<String> = emptyList(),
        val vocabulary: List<String> = emptyList(),
        val smart: Boolean = true,
        val sourceText: String = "",
    )

    /** [model] as the API names it, without `models/`; blank is [MODEL]. */
    fun modelId(model: String): String = model.trim().removePrefix("models/").trim().ifEmpty { MODEL }

    /** Whether [model] is a Live API model, which streams the clip as it is said. */
    fun isLive(model: String): Boolean = modelId(model).endsWith("-live")

    /** The whole-clip model behind [model]: the one a clip the stream could not finish goes to. */
    fun clipModel(model: String): String = modelId(model).removeSuffix("-live")

    /**
     * Sends [samples] (16 kHz mono) as one clip and returns the transcript,
     * trimmed. Ogg Opus where the library is here, WAV otherwise. A request
     * the API refuses with a 400 while naming languages is sent once more
     * naming none: a keyboard language the model does not list is refused
     * outright, and the model tells languages apart well by itself.
     */
    fun transcribe(apiKey: String, model: String, samples: FloatArray, request: Request): String {
        val opus = OpusEncoder.encode(samples)
        if (opus == null) OpusEncoder.requestLibrary()
        val audio = opus ?: WavEncoder.encode(samples)
        val mimeType = if (opus != null) OpusEncoder.MIME_TYPE else "audio/wav"
        val base64 = java.util.Base64.getEncoder().encodeToString(audio)
        val url = ServiceEndpoints.base(ServiceEndpoint.GEMINI) + INTERACTIONS
        fun send(asked: Request): String = parseText(
            ToolHttp.postJson(
                url = url,
                body = requestBody(clipModel(model), base64, mimeType, asked),
                timeoutMs = TranscriptionClient.readTimeoutMs(samples.size),
                headers = mapOf("x-goog-api-key" to apiKey.trim()),
                source = NetSource.TRANSCRIPTION,
                route = INTERACTIONS,
            ),
        )
        return try {
            send(request)
        } catch (e: ToolHttpException) {
            if (e.status != 400 || request.languages.isEmpty()) throw e
            send(request.copy(languages = emptyList()))
        }
    }

    /** The JSON body of one whole-clip request. */
    internal fun requestBody(model: String, audioBase64: String, mimeType: String, request: Request): String =
        buildJsonObject {
            put("model", "models/$model")
            putJsonArray("input") {
                addJsonObject {
                    put("type", "audio")
                    put("data", audioBase64)
                    put("mime_type", mimeType)
                }
            }
            putJsonObject("generation_config") {
                putJsonObject("transcription_config") {
                    if (request.languages.isNotEmpty()) putJsonArray("language_codes") { request.languages.forEach { add(it) } }
                    val words = vocabulary(request.vocabulary)
                    if (words.isNotEmpty()) putJsonArray("custom_vocabulary") { words.forEach { add(it) } }
                    val source = source(request)
                    when {
                        !request.smart -> put("mode", "verbatim")
                        source.isEmpty() -> put("mode", "smart")
                        else -> putJsonObject("mode") {
                            put("type", "smart")
                            put("source_text", source)
                        }
                    }
                }
            }
        }.toString()

    /**
     * The transcript out of an interaction: `output_text` where the answer
     * carries it, else the text parts of its model output steps, else of its
     * `outputs`. Wrapped in `interaction` or not. Empty for none.
     */
    internal fun parseText(body: String): String {
        val root = runCatching { Json.parseToJsonElement(body) as? JsonObject }.getOrNull() ?: return ""
        val interaction = root["interaction"] as? JsonObject ?: root
        interaction.str("output_text")?.let { return it.trim() }
        val steps = (interaction["steps"] as? JsonArray).orEmpty()
            .mapNotNull { it as? JsonObject }
            .filter { it.str("type") == null || it.str("type") == "model_output" }
            .flatMap { (it["content"] as? JsonArray).orEmpty() }
        val fromSteps = textOf(steps)
        if (fromSteps.isNotEmpty()) return fromSteps.trim()
        return textOf((interaction["outputs"] as? JsonArray).orEmpty()).trim()
    }

    private fun textOf(parts: List<JsonElement>): String = parts.mapNotNull { it as? JsonObject }
        .filter { it.str("type") == null || it.str("type") == "text" }
        .mapNotNull { it.str("text") }
        .joinToString("")

    private fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

    private fun vocabulary(words: List<String>): List<String> =
        words.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_VOCABULARY)

    /** The text a phrase may edit, or none when it is over [MAX_SOURCE_CHARS]: half of it would be the wrong text to edit. */
    private fun source(request: Request): String =
        if (!request.smart) "" else request.sourceText.trim().takeIf { it.length <= MAX_SOURCE_CHARS }.orEmpty()

    private val WHITESPACE = Regex("\\s+")

    // ---- the Live API ----

}
