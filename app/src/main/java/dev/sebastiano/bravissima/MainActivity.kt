package dev.sebastiano.bravissima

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val store = (application as BravissimaApplication).container.deviceStore
        setContent {
            val dynamicColor by store.dynamicColor.collectAsStateWithLifecycle(initialValue = true)
            BravissimaTheme(dynamicColor = dynamicColor) {
                BravissimaRoot(vm)
            }
        }
    }
}
