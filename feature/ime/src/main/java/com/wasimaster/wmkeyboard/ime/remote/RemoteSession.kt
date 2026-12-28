package com.wasimaster.wmkeyboard.ime.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Why a remote could not do what it was asked. */
class RemoteException(val reason: Reason, message: String? = null, cause: Throwable? = null) : Exception(message ?: reason.name, cause) {
    enum class Reason {
        /** Nothing answered at the address: the TV is off, asleep, or on another network. */
        UNREACHABLE,

        /** The TV no longer knows this phone: pair it again. */
        NOT_PAIRED,

        /** The TV said no: the prompt was declined, or the code was wrong. */
        REFUSED,

        /** A Roku with Control by mobile apps switched off. */
        BLOCKED,

        /** No answer in time: a prompt on the TV that nobody accepted. */
        TIMED_OUT,
    }
}

internal val RemoteJson = Json { ignoreUnknownKeys = true }

internal fun JsonElement?.obj(): JsonObject? = this as? JsonObject

internal fun JsonObject.str(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull

internal fun JsonObject.child(key: String): JsonObject? = this[key] as? JsonObject

internal fun parseObject(text: String): JsonObject? = runCatching { RemoteJson.parseToJsonElement(text) as? JsonObject }.getOrNull()

/** The name a remote shows a TV when it asks to be allowed. */
internal const val CLIENT_NAME = "WM Keyboard"

