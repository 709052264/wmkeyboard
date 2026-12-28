package com.wasimaster.wmkeyboard.app

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeQuantityString
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.script.LanguageRegistry
import com.wasimaster.wmkeyboard.core.util.requireInputStream
import com.wasimaster.wmkeyboard.core.vocab.VocabImportLanguage
import com.wasimaster.wmkeyboard.core.vocab.VocabPackFile
import com.wasimaster.wmkeyboard.core.vocab.VocabPacks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The app's id for a language an imported file names: a locale tag
 * (`es_ES`) or the language's English or own name. Null for anything else;
 * `byId` would fall back.
 */
internal fun vocabLanguageId(stated: String): String? {
    val tag = stated.trim().replace('_', '-')
    for (id in listOf(stated.trim(), tag, tag.substringBefore('-'))) {
        LanguageRegistry.all.firstOrNull { it.id.equals(id, ignoreCase = true) }?.let { return it.id }
    }
    return LanguageRegistry.all.firstOrNull {
        it.englishName.equals(tag, ignoreCase = true) || it.displayName.equals(tag, ignoreCase = true)
    }?.id
}

/** What [VocabImportLanguage] needs to know of [read]. */
internal fun vocabImportItem(read: VocabPacks.ReadResult.Read): VocabImportLanguage.Item {
    val catalog = read.catalogEntry
    return VocabImportLanguage.Item(
        packFile = read.packFile,
        language = catalog?.langId ?: VocabImportLanguage.resolve(read.stated, ::vocabLanguageId),
        fixed = catalog != null,
    )
}

