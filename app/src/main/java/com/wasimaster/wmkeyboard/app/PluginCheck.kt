package com.wasimaster.wmkeyboard.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.wasimaster.wmkeyboard.core.plugins.PluginFile
import com.wasimaster.wmkeyboard.core.plugins.PluginPackage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

/**
 * Reads and checks one plugin file, the one [open] opens, for an install dialog.
 *
 * Off the main thread, because the check compiles every regular expression in
 * the manifest's grammars. Each file has a check of its own that keeps its own
 * answer, so a late one can't show up for another file.
 */
internal class PluginCheck(private val open: () -> InputStream) {

    /** The file, or null until it has been checked. Only this can be installed. */
    var result: PluginPackage? by mutableStateOf(null)
        private set

    /** Fills in [result], unless it is cancelled first. */
    suspend fun run(dispatcher: CoroutineDispatcher = Dispatchers.IO) {
        if (result == null) result = withContext(dispatcher) { readNow(open) }
    }

    companion object {
        /**
         * [PluginFile.open], and [PluginPackage.UNREADABLE] when anything goes
         * wrong, so a check that fails never passes. Not for the main thread.
         */
        fun readNow(open: () -> InputStream): PluginPackage =
            runCatching { open().use(PluginFile::open) }.getOrDefault(PluginPackage.UNREADABLE)
    }
}

/** The plugin file [open] opens, or null while it is being checked. [request] says which file that is. */
@Composable
internal fun rememberPluginPackage(request: Any, open: () -> InputStream): PluginPackage? {
    val check = remember(request) { PluginCheck(open) }
    LaunchedEffect(check) { check.run() }
    return check.result
}

