package dev.cmdrchara.songlass.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Application-owned Cast integration avoids coupling shared screens to the Android app module. */
interface AndroidCastHost {
    val isCastAvailable: Boolean
    fun openCastPicker(context: Context)
}

@Composable
actual fun rememberCastPicker(): (() -> Unit)? {
    val context = LocalContext.current
    val host = context.applicationContext as? AndroidCastHost
    return remember(context, host) {
        if (host?.isCastAvailable == true) ({ host.openCastPicker(context) }) else null
    }
}
