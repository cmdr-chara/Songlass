package dev.cmdrchara.songlass.cast

import android.content.DialogInterface
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.mediarouter.app.MediaRouteChooserDialogFragment
import androidx.mediarouter.app.MediaRouteControllerDialogFragment
import dev.cmdrchara.songlass.SonglassApplication

/** Uses Cast's actual device chooser/controller, hosted independently of Compose navigation. */
class CastPickerActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager = (application as SonglassApplication).castManager
        val context = manager.initialize() ?: run { finish(); return }
        if (savedInstanceState != null) return
        if (context.sessionManager.currentCastSession?.isConnected == true) {
            ClosingCastController().show(supportFragmentManager, "cast-controller")
        } else {
            val selector = context.mergedSelector ?: run { finish(); return }
            ClosingCastChooser().apply { routeSelector = selector }
                .show(supportFragmentManager, "cast-chooser")
        }
    }
}

class ClosingCastChooser : MediaRouteChooserDialogFragment() {
    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        activity?.finish()
    }
}

class ClosingCastController : MediaRouteControllerDialogFragment() {
    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        activity?.finish()
    }
}
