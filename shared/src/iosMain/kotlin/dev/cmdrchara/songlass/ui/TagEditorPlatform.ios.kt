package dev.cmdrchara.songlass.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dev.cmdrchara.songlass.core.model.FileTagEditor
import dev.cmdrchara.songlass.core.model.TagEditRequest
import dev.cmdrchara.songlass.core.tags.BulkTagEditor
import dev.cmdrchara.songlass.core.tags.BulkTagPermissionResult

@Composable
actual fun rememberTagCoverPicker(onSelected: (String) -> Unit): (() -> Unit)? = null

@Composable
actual fun rememberTagSaver(editor: FileTagEditor, onResult: (TagSaveResult) -> Unit): ((TagEditRequest) -> Unit)? = null

@Composable
actual fun BulkTagPermissionHost(editor: BulkTagEditor) {
    val state by editor.state.collectAsState()
    LaunchedEffect(state.permission?.id) {
        state.permission?.let { editor.permissionResult(it.id, BulkTagPermissionResult.Unavailable) }
    }
}
