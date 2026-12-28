package com.wasimaster.wmkeyboard.core.music

import kotlinx.serialization.Serializable

/**
 * Where a recognised song can be opened. [id] is stored in the history file
 * and in the settings, so never rename one.
 */
enum class MusicLink(val id: String, val label: String) {
    SPOTIFY("spotify", "Spotify"),
    APPLE_MUSIC("apple_music", "Apple Music"),
    DEEZER("deezer", "Deezer"),
    YOUTUBE("youtube", "YouTube"),
    YOUTUBE_MUSIC("youtube_music", "YouTube Music"),

    /** AudD's song.link page, which lists every store the song is on. */
    SONG_LINK("song_link", "song.link"),
    MUSICBRAINZ("musicbrainz", "MusicBrainz"),
    SHAZAM("shazam", "Shazam"),
    ;

    companion object {
        fun of(id: String?): MusicLink? = entries.firstOrNull { it.id == id }
    }
}

/**
 * One recognised song: what the service said about it, and where it can be
 * opened. [via] is the provider type id that answered (`audd`, `acrcloud`,
 * …), [offsetMs] where in the song the clip was taken from
 * when the service knows, [score] its confidence in 0..100 when it gives one.
 *
 * Serializable because the history file keeps these as they came.
 */
@Serializable
data class SongMatch(
    val title: String,
    val artist: String,
    val album: String = "",
    val year: String = "",
    val label: String = "",
    val durationMs: Long = 0,
    val offsetMs: Long = 0,
    val score: Int = 0,
    val links: Map<String, String> = emptyMap(),
    val artUrl: String? = null,
    val isrc: String = "",
    val via: String = "",
) {
    val hasArt: Boolean get() = !artUrl.isNullOrBlank()

    fun link(kind: MusicLink): String? = links[kind.id]?.takeIf { it.isNotBlank() }

    /** The links this match has, in [MusicLink] order. */
    val openable: List<MusicLink> get() = MusicLink.entries.filter { link(it) != null }

    /** A song is the same song when its title and artist read the same, whatever service named it. */
    val identity: String get() = (title.trim() + "\u0000" + artist.trim()).lowercase()

    companion object {
    }
}

