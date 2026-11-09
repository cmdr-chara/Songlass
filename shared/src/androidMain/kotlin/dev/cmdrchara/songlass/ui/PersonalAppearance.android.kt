package dev.cmdrchara.songlass.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Typeface
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

actual val supportsPlayerImmersiveMode: Boolean = true

@Composable
actual fun PlayerImmersiveMode(enabled: Boolean) {
    val view = LocalView.current
    val activity = remember(view) { view.context.activity() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(activity, lifecycle, enabled) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val oldBehavior = controller?.systemBarsBehavior
        fun hideBars() {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        }
        val observer = LifecycleEventObserver { _, event ->
            if (enabled && event == Lifecycle.Event.ON_RESUME) hideBars()
        }
        if (enabled) {
            hideBars()
            lifecycle.addObserver(observer)
        }
        onDispose {
            lifecycle.removeObserver(observer)
            if (enabled) {
                controller?.show(WindowInsetsCompat.Type.systemBars())
                oldBehavior?.let { controller?.systemBarsBehavior = it }
            }
        }
    }
}

private fun Context.activity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.takeIf { it !== this }?.activity()
    else -> null
}

@Composable
actual fun rememberPersonalFont(id: String?, onImported: (String) -> Unit): PersonalFont? {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val currentImported by rememberUpdatedState(onImported)
    val folder = remember(context) { File(context.filesDir, "personal-fonts") }
    val names = remember(context) { context.getSharedPreferences("personal-font-names", Context.MODE_PRIVATE) }
    var family by remember(id) { mutableStateOf<FontFamily?>(null) }
    var name by remember(id) { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(id) {
        family = null
        name = null
        if (id != null && id.matches(Regex("[a-f0-9]{64}"))) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val file = File(folder, id)
                    check(file.isFile && file.length() in 12..MAX_FONT_BYTES.toLong())
                    FontFamily(Typeface.createFromFile(file))
                }.getOrNull()
            }
            family = loaded
            name = if (loaded != null) names.getString(id, null) else null
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true
            failed = false
            scope.launch {
                try {
                    val imported = withContext(Dispatchers.IO) {
                        val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                            if (it.moveToFirst()) it.getString(0) else null
                        } ?: "Custom font"
                        check(displayName.substringAfterLast('.', "").lowercase() in setOf("ttf", "otf"))
                        val bytes = context.contentResolver.openInputStream(uri)?.use { stream -> stream.readNBytes(MAX_FONT_BYTES + 1) }
                            ?: error("Cannot read font")
                        check(bytes.size in 12..MAX_FONT_BYTES)
                        check(bytes.take(4).toByteArray().contentEquals(byteArrayOf(0, 1, 0, 0)) ||
                            bytes.take(4).toByteArray().contentEquals("OTTO".toByteArray()))
                        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
                        check(folder.isDirectory || folder.mkdirs())
                        val temporary = File.createTempFile("import-", ".font", folder)
                        try {
                            temporary.writeBytes(bytes)
                            Typeface.createFromFile(temporary) // Validate before activating or replacing any font.
                            ensureActive()
                            Files.move(temporary.toPath(), File(folder, hash).toPath(),
                                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
                        } finally { temporary.delete() }
                        names.edit().putString(hash, displayName.take(160)).apply()
                        hash
                    }
                    currentImported(imported)
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { failed = true }
                finally { busy = false }
            }
        }
    }
    return PersonalFont(family, name, busy, failed) { if (!busy) launcher.launch(arrayOf("*/*")) }
}

private const val MAX_FONT_BYTES = 16 * 1024 * 1024
