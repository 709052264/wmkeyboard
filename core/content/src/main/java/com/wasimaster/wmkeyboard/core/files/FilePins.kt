package com.wasimaster.wmkeyboard.core.files

import android.content.Context

/** A folder remembered by the file manager: where it is and what to call it (a document has no name in its path). */
data class FilePin(val path: String, val label: String)

