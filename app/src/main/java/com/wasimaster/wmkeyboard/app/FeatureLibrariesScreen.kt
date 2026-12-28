package com.wasimaster.wmkeyboard.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.app.storage.FeatureLibraryInfo
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Check
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Extension
import com.wasimaster.wmkeyboard.core.localllm.LlamaCpp
import com.wasimaster.wmkeyboard.core.localllm.NpuSupport
import com.wasimaster.wmkeyboard.core.modules.FeatureModules
import com.wasimaster.wmkeyboard.core.modules.FeatureModules.awaitInstalled
import com.wasimaster.wmkeyboard.core.modules.ModuleGate
import com.wasimaster.wmkeyboard.core.modules.ModuleState
import com.wasimaster.wmkeyboard.core.modules.NativeConsent
import com.wasimaster.wmkeyboard.core.modules.NativeDelivery
import com.wasimaster.wmkeyboard.core.modules.NativePin
import com.wasimaster.wmkeyboard.core.netlog.InternetPermission
import com.wasimaster.wmkeyboard.core.settings.MeteredDecision
import com.wasimaster.wmkeyboard.core.voice.whisper.WhisperCppGpu
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import com.wasimaster.wmkeyboard.core.modules.GoogleLibraries

/**
 * One job a phone can have a library for. Usually one gate; the NPU's shared
 * libraries and this chip's stub and skel are separate gates that only work
 * together, so they read as one row. [bytes] is 0 on Play, which publishes no
 * sizes before a download starts.
 */
internal class FeatureLibraryRow(
    val id: String,
    val info: FeatureLibraryInfo,
    val gates: List<String>,
    val files: List<String>,
    val bytes: Long,
    val licences: List<String>,
)

/** What the Feature libraries page lists on this build and this phone. */
internal object FeatureLibraryList {

    const val ROUTE = "feature_libraries"

    /** The NPU's gate; each chip's own is this with `-<arch>` after it. */
    private const val NPU = "npu"

    /** The GPU and NPU builds' gates: a phone can use at most one of each kind per runtime. */
    private val GPU_GATES = setOf("llamagpu", "llamavulkan", "llamanpu", "whispervulkan")

    /** Every library this phone can use. Empty on a build that carries them all in its APK. */
    val rows: List<FeatureLibraryRow> by lazy {
        val chip = NpuSupport.soc?.let(NpuSupport::runtimeLibraries).orEmpty()
        val gpu = setOfNotNull(LlamaCpp.gpuGateId, LlamaCpp.npuGateId, WhisperCppGpu.gateId)
        if (NativeDelivery.active) {
            fromPins(NativeDelivery.pins(), chip, gpu, offline = !InternetPermission.granted)
        } else {
            val modules = FeatureModules.playModules.filter { FeatureModules.gate(it)?.onDemand == true }
            fromModules(modules, chip.isNotEmpty(), gpu)
        }
    }

    /** Whether the page has anything to show, for the rows that lead to it. */
    val offered: Boolean get() = false // [strip]

    /**
     * A build with native delivery. A library the phone could never run is
     * left out: another chip's NPU files, the GPU builds this phone's GPU does
     * not take ([gpuGates] holds the ones it does), on the offline build the engines whose models it cannot get,
     * and Google's libraries while they are switched off ([GoogleLibraries]).
     * "Download all" would fetch them for nothing.
     */
    fun fromPins(
        pins: List<NativePin>,
        chipLibraries: List<String>,
        gpuGates: Set<String>,
        offline: Boolean,
    ): List<FeatureLibraryRow> = pins
        .filter { pin ->
            when {
                GoogleLibraries.blocks(pin.gate) -> false
                offline && pin.gate in OFFLINE_USELESS_GATES -> false
                pin.gate in GPU_GATES -> pin.gate in gpuGates
                // Qualcomm's shared QNN libraries, for a Snapdragon only:
                // a Dimensity or a Tensor takes its own dispatch library.
                pin.gate == NPU -> chipLibraries.any { it.startsWith("libQnn") }
                pin.gate.startsWith("$NPU-") -> pin.name in chipLibraries
                else -> true
            }
        }
        .groupBy { if (it.gate.startsWith("$NPU-")) NPU else it.gate }
        .mapNotNull { (id, group) ->
            val info = FeatureLibraryInfo.byGate[id] ?: return@mapNotNull null
            FeatureLibraryRow(
                id = id,
                info = info,
                gates = group.map { it.gate }.distinct(),
                files = group.map { it.name },
                bytes = group.sumOf { it.size },
                licences = group.mapNotNull { it.licence }.distinct(),
            )
        }

    /** The Play build: whole modules, with no file names or sizes until Play reports them. */
    fun fromModules(modules: List<String>, hasNpu: Boolean, gpuGates: Set<String>): List<FeatureLibraryRow> = modules
        .filter { module ->
            when (module) {
                NPU -> hasNpu
                in GPU_GATES -> module in gpuGates
                else -> true
            }
        }
        .mapNotNull { module ->
            val info = FeatureLibraryInfo.byGate[module] ?: return@mapNotNull null
            FeatureLibraryRow(module, info, listOf(module), emptyList(), 0L, emptyList())
        }

    fun gateOf(name: String): ModuleGate? = NativeDelivery.gate(name) ?: FeatureModules.gate(name)

    fun isHere(row: FeatureLibraryRow): Boolean = row.gates.all { gateOf(it)?.installed != false }

    /** How many libraries are not on the phone, for what a restored backup says. */
    fun missingCount(): Int = rows.count { !isHere(it) }

    /** The ids of the rows on the phone, as gates finish, fail and get imported. */
    fun here(rows: List<FeatureLibraryRow>): Flow<Set<String>> {
        val states = rows.flatMap { it.gates }.distinct().mapNotNull(::gateOf).map { it.state }
        return combine(states) { _ -> idsHere(rows) }.distinctUntilChanged()
    }

    fun idsHere(rows: List<FeatureLibraryRow>): Set<String> = rows.filter(::isHere).mapTo(HashSet()) { it.id }
}

