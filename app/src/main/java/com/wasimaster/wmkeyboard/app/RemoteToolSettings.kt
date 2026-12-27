package com.wasimaster.wmkeyboard.app

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.AppToast as Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FileOpen
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Lan
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Search
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Tv
import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import com.wasimaster.wmkeyboard.ime.remote.FoundDevice
import com.wasimaster.wmkeyboard.ime.remote.IrBlaster
import com.wasimaster.wmkeyboard.ime.remote.IrCatalog
import com.wasimaster.wmkeyboard.ime.remote.IrCodes
import com.wasimaster.wmkeyboard.ime.remote.RemoteDevice
import com.wasimaster.wmkeyboard.ime.remote.RemoteException
import com.wasimaster.wmkeyboard.ime.remote.RemoteKey
import com.wasimaster.wmkeyboard.ime.remote.RemoteKind
import com.wasimaster.wmkeyboard.ime.remote.RemoteStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.wasimaster.wmkeyboard.ime.R as ImeR

private fun pairFailure(kind: RemoteKind, reason: RemoteException.Reason?): Int = when (reason) {
    RemoteException.Reason.BLOCKED -> R.string.tooldetail_remote_pair_roku_blocked
    RemoteException.Reason.REFUSED, RemoteException.Reason.NOT_PAIRED -> R.string.tooldetail_remote_pair_refused
    RemoteException.Reason.TIMED_OUT -> R.string.tooldetail_remote_pair_timed_out
    else -> if (kind == RemoteKind.ANDROID_TV) R.string.tooldetail_remote_pair_unreachable_atv else R.string.tooldetail_remote_pair_unreachable
}

