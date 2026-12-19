package dev.sebastiano.bravissima

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.sebastiano.bravissima.protocol.model.LinkPhase
import dev.sebastiano.bravissima.protocol.model.SoundbarFeature
import dev.sebastiano.bravissima.quick.VolumeKeyStepper
import dev.sebastiano.bravissima.ui.BravissimaRoot
import dev.sebastiano.bravissima.ui.theme.BravissimaTheme

class MainActivity : ComponentActivity() {
    private val vm: BravissimaViewModel by viewModels()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val step = VolumeKeyStepper.stepForKeyEvent(event, vm.state.value)
        if (step != null) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                vm.setLevel(SoundbarFeature.VOLUME, step)
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        vm.requestRoute(intent.getStringExtra(EXTRA_ROUTE))
        handleAuthRedirect(intent)
    }

    private fun handleAuthRedirect(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "ssh-app" && data.host == "signin") {
            vm.handleGrpcAuthRedirect(data.toString())
        }
    }

    override fun onResume() {
        super.onResume()
        // Returning to the foreground is a good moment to retry immediately instead of
        // waiting for the background reconnect backoff after the soundbar/network came back.
        if (vm.storedDevice.value != null && vm.state.value.link == LinkPhase.DISCONNECTED) {
            vm.retry()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        vm.requestRoute(intent?.getStringExtra(EXTRA_ROUTE))
        handleAuthRedirect(intent)
        val store = (application as BravissimaApplication).container.deviceStore
        setContent {
            val dynamicColor by store.dynamicColor.collectAsStateWithLifecycle(initialValue = true)
            BravissimaTheme(dynamicColor = dynamicColor) {
                BravissimaRoot(vm)
            }
        }
    }

    companion object {
        const val EXTRA_ROUTE = "dev.sebastiano.bravissima.ROUTE"
    }
}
