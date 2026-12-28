package com.wasimaster.wmkeyboard.core.todo

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.util.Log
import kotlinx.serialization.json.Json
import java.io.File
import java.io.RandomAccessFile
import java.util.TimeZone
import java.util.UUID

/**
 * A task app whose content provider speaks the OpenTasks contract, which is
 * what DAVx5 syncs CalDAV task lists into (#920). Tasks.org ships a copy of
 * the same provider under its own authority and permissions.
 *
 * jtx Board is the third app DAVx5 offers, and is not here on purpose: its
 * provider answers only callers that say they are a sync adapter, and a
 * write made that way is marked as already synced, so DAVx5 would never send
 * it to the server.
 */
enum class TaskApp(
    val authority: String,
    val packageName: String,
    val readPermission: String,
    val writePermission: String,
) {
    OPENTASKS("org.dmfs.tasks", "org.dmfs.tasks", "org.dmfs.permission.READ_TASKS", "org.dmfs.permission.WRITE_TASKS"),
    TASKS_ORG("org.tasks.opentasks", "org.tasks", "org.tasks.permission.READ_TASKS", "org.tasks.permission.WRITE_TASKS"),
    ;

    val permissions: Array<String> get() = arrayOf(readPermission, writePermission)

    companion object {
        fun of(authority: String): TaskApp? = entries.firstOrNull { it.authority == authority }
    }
}

