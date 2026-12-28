package com.wasimaster.wmkeyboard.core.music

import androidx.annotation.StringRes
import com.wasimaster.wmkeyboard.tools.R

/**
 * The shapes a recognised song can be typed in. [id] is stored in the
 * settings, so never rename one.
 */
enum class MusicTextFormat(val id: String, @StringRes val labelRes: Int) {
    /** "Title – Artist" */
    TITLE_ARTIST("title_artist", R.string.core_tools_music_format_title_artist),

    /** "Artist – Title" */
    ARTIST_TITLE("artist_title", R.string.core_tools_music_format_artist_title),

    /** "Title – Artist (Album, 2019)" */
    WITH_ALBUM("with_album", R.string.core_tools_music_format_with_album),

    /** The first link the match has: song.link, Spotify, Apple Music, Deezer, YouTube. */
    LINK("link", R.string.core_tools_music_format_link),

    /** "Title – Artist" with the link on the next line. */
    TITLE_ARTIST_LINK("title_artist_link", R.string.core_tools_music_format_title_artist_link),

    /** "🎵 Now playing: Title – Artist" */
    NOW_PLAYING("now_playing", R.string.core_tools_music_format_now_playing),
    ;

    companion object {
        fun of(id: String?): MusicTextFormat? = entries.firstOrNull { it.id == id }
    }
}

