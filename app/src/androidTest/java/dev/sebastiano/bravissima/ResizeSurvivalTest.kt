package dev.sebastiano.bravissima

import android.os.ParcelFileDescriptor
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.FileInputStream
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

/** Regression: compact → medium window growth must keep MainActivity alive and in place. */
@RunWith(AndroidJUnit4::class)
class ResizeSurvivalTest {
    private fun shell(command: String) {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val fd: ParcelFileDescriptor = automation.executeShellCommand(command)
        FileInputStream(fd.fileDescriptor).use { input ->
            val buffer = ByteArray(256)
            while (input.read(buffer) != -1) { }
        }
        fd.close()
    }

    @Test
    fun phoneToMediumResizeKeepsTheActivityResumed() {
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            scenario.onActivity { activity ->
                assertFalse("launched activity should not be finishing", activity.isFinishing)
            }
            shell("wm size 1700x2424")
            Thread.sleep(1_800)
            scenario.onActivity { activity ->
                assertFalse("activity must survive compact → medium", activity.isFinishing)
                assertFalse("activity must not be destroyed by resize", activity.isDestroyed)
            }
        } finally {
            runCatching { shell("wm size reset") }
            scenario.close()
        }
    }
}
