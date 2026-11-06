package dev.cmdrchara.songlass.ui

import android.app.Activity
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import dev.cmdrchara.songlass.core.model.FileTagEditor
import dev.cmdrchara.songlass.core.model.TagEditRequest
import dev.cmdrchara.songlass.core.model.TagEditSourceChangedException
import dev.cmdrchara.songlass.core.tags.BulkTagEditor
import dev.cmdrchara.songlass.core.tags.BulkTagPermissionResult
import dev.cmdrchara.songlass.core.tags.TagRecoveryRequiredException
import dev.cmdrchara.songlass.core.tags.TagWriteConsentRequiredException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
actual fun rememberTagCoverPicker(onSelected: (String) -> Unit): (() -> Unit)? {
    val result by rememberUpdatedState(onSelected)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { result(it.toString()) } }
    return { picker.launch(arrayOf("image/jpeg", "image/png")) }
}

@Composable
actual fun rememberTagSaver(editor: FileTagEditor, onResult: (TagSaveResult) -> Unit): ((TagEditRequest) -> Unit)? {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val result by rememberUpdatedState(onResult)
    var pending by remember { mutableStateOf<TagEditRequest?>(null) }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { response ->
        val request = pending
        pending = null
        if (response.resultCode != Activity.RESULT_OK || request == null) result(TagSaveResult.PermissionDenied)
        else scope.launch {
            try { editor.save(request); result(TagSaveResult.Saved) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: TagEditSourceChangedException) { result(TagSaveResult.SourceChanged) }
            catch (_: TagRecoveryRequiredException) { result(TagSaveResult.RecoveryRequired) }
            catch (_: Exception) { result(TagSaveResult.Failed) }
        }
    }
    return { request ->
        if (pending == null) scope.launch {
            try { editor.save(request); result(TagSaveResult.Saved) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: TagEditSourceChangedException) { result(TagSaveResult.SourceChanged) }
            catch (_: TagRecoveryRequiredException) { result(TagSaveResult.RecoveryRequired) }
            // Only the dedicated write-open signal can be fixed by MediaStore write consent.
            // A read denial or a provider failure is reported as is; asking for write access
            // there cannot help and would widen the app's access for no reason.
            catch (_: TagWriteConsentRequiredException) {
                val uri = Uri.parse(request.track.uri)
                try {
                    val sender = MediaStore.createWriteRequest(context.contentResolver, listOf(uri)).intentSender
                    pending = request
                    consent.launch(IntentSenderRequest.Builder(sender).build())
                } catch (_: Exception) { pending = null; result(TagSaveResult.Failed) }
            } catch (_: Exception) { result(TagSaveResult.Failed) }
        }
    }
}

@Composable
actual fun BulkTagPermissionHost(editor: BulkTagEditor) {
    val context = LocalContext.current
    val state by editor.state.collectAsState()
    // ActivityResultRegistry restores a pending prompt across rotation. Remember its exact
    // batch token as well so recreation neither relaunches it nor authorizes a different batch.
    // The editor state is the authority: after process death it is Idle, so a restored token
    // must be dropped instead of blocking the next batch's prompt forever.
    var launchedId by rememberSaveable { mutableStateOf<String?>(null) }
    val consent = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { response ->
        val id = launchedId
        launchedId = null
        if (id != null) editor.permissionResult(id,
            if (response.resultCode == Activity.RESULT_OK) BulkTagPermissionResult.Granted else BulkTagPermissionResult.Denied)
    }
    val request = state.permission
    LaunchedEffect(request?.id, launchedId) {
        if (request == null) {
            if (launchedId != null) launchedId = null
            return@LaunchedEffect
        }
        if (launchedId == request.id) return@LaunchedEffect
        try {
            val uris = request.uris.map(Uri::parse)
            val sender = MediaStore.createWriteRequest(context.contentResolver, uris).intentSender
            launchedId = request.id
            consent.launch(IntentSenderRequest.Builder(sender).build())
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) {
            launchedId = null
            editor.permissionResult(request.id, BulkTagPermissionResult.Unavailable)
        }
    }
}
