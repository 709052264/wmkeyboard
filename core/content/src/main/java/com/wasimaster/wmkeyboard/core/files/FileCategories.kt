package com.wasimaster.wmkeyboard.core.files

import android.content.Context
import android.provider.MediaStore
import java.io.File

/** A view across the whole phone by kind, as the Places tiles offer them. */
enum class FileCategory(val kinds: Set<FileKind>) {
    IMAGES(setOf(FileKind.IMAGE)),
    VIDEOS(setOf(FileKind.VIDEO)),
    AUDIO(setOf(FileKind.AUDIO)),
    DOCUMENTS(setOf(FileKind.PDF, FileKind.DOC, FileKind.SHEET, FileKind.SLIDES, FileKind.TEXT, FileKind.EBOOK)),
    APKS(setOf(FileKind.APK)),
    ARCHIVES(setOf(FileKind.ARCHIVE)),

    /** Anything over [LARGE_BYTES], biggest first: what to clear when the phone is full. */
    LARGE(emptySet()),
}

