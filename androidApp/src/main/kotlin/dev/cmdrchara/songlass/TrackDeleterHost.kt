package dev.cmdrchara.songlass

import android.app.Activity
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import dev.cmdrchara.songlass.ui.LocalTrackDeleter
import dev.cmdrchara.songlass.ui.TrackDeleter
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Provides file deletion through MediaStore's consent dialog. The Activity Result launcher keeps
 * the decision on this activity, so the caller only awaits a suspend boolean.
 */
@Composable
fun ProvideTrackDeleter(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    var pending by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        pending?.complete(result.resultCode == Activity.RESULT_OK)
        pending = null
    }
    val deleter = remember(resolver) {
        TrackDeleter { tracks ->
            val uris = tracks.mapNotNull { track ->
                track.uri.takeIf { it.startsWith("content://") }?.let(Uri::parse)
            }
            if (uris.isEmpty()) return@TrackDeleter false
            val request = runCatching {
                MediaStore.createDeleteRequest(resolver, uris)
            }.getOrNull() ?: return@TrackDeleter false
            val intentSender = request.intentSender
            val decision = CompletableDeferred<Boolean>()
            pending = decision
            withContext(Dispatchers.Main) {
                launcher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            decision.await()
        }
    }
    CompositionLocalProvider(LocalTrackDeleter provides deleter, content = content)
}
