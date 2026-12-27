package com.wasimaster.wmkeyboard.core.tools

/**
 * When the AI chat reads its answers out (#1402), in the phone's voice or a
 * downloaded one, like a voice assistant.
 */
enum class AiSpeakReplies(val id: String) {
    /** Never: answers are only written. */
    OFF("off"),

    /**
     * After a question asked by voice: the chat's microphone, or the
     * assistant's Ask by voice. A typed question gets a written answer only.
     */
    VOICE("voice"),

    /** Every answer, typed question or spoken. */
    ALWAYS("always"),
    ;

    companion object {
        fun of(id: String?): AiSpeakReplies = entries.firstOrNull { it.id == id } ?: VOICE
    }
}

