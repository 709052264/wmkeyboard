package com.wasimaster.wmkeyboard.core.tools.speedtest

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The four steps of a run, in the order they go. */
enum class SpeedTestPhase { META, PING, DOWNLOAD, UPLOAD }

/** How a speed is written: megabits per second, or megabytes per second. */
enum class SpeedUnit { MBPS, MBYTES }

/**
 * One finished run, as stored (the last one is kept in the settings) and as
 * drawn on the card. Speeds are megabits per second; times are milliseconds.
 */
@Serializable
data class SpeedTestResult(
    val downMbps: Double,
    /** Null when the run skipped the upload phase. */
    val upMbps: Double? = null,
    val pingMs: Double,
    val jitterMs: Double,
    /** The download phase's 200 ms samples, for the card's sparkline. */
    val downSamples: List<Float> = emptyList(),
    val upSamples: List<Float> = emptyList(),
    val isp: String = "",
    /** Never drawn on the card unless the user turned that on. */
    val ip: String = "",
    val serverName: String = "",
    /** The server's city, or Cloudflare's data-centre code. */
    val serverCity: String = "",
    /** When the run finished, epoch milliseconds. */
    val at: Long = 0L,
    /** Bytes moved in both directions together, for the data note. */
    val bytesMoved: Long = 0L,
) {
    fun encode(): String = json.encodeToString(serializer(), this)

    companion object {
        private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        fun decode(text: String?): SpeedTestResult? =
            text?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() }
    }
}
