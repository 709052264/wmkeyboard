package com.wasimaster.wmkeyboard.core.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns

/**
 * One folder added to the file manager through Android's folder picker (#1267).
 * [uri] is the tree the picker granted; [root] is its top folder as a document.
 */
data class FileTree(
    val uri: String,
    val root: String,
    val label: String,
    val kind: Kind,
) {
    /** What the folder is on, for its icon: the phone, a removable volume, or somewhere an app reaches (a server, a cloud). */
    enum class Kind { PHONE, REMOVABLE, ELSEWHERE }
}

