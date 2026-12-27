package app.homecontrol.ui

import android.app.Application
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.homecontrol.data.Automation
import app.homecontrol.data.Brand
import app.homecontrol.data.Device
import app.homecontrol.data.DeviceState
import app.homecontrol.data.Settings
import app.homecontrol.data.Store
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real screens with made-up devices into docs/previews, so the design can be
 * looked at without a phone. Run: ./gradlew :app:testDebugUnitTest --tests '*PreviewScreenshots*'
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
class PreviewScreenshots {
    @get:Rule val compose = createComposeRule()

    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    private fun show(hour: Int, states: Map<String, DeviceState> = EVENING, withDevices: Boolean = true): HomeViewModel {
        val store = Store(app)
        store.saveSettings(Settings(hueBridgeIp = "192.168.1.20", hueUsername = "preview", tapoEmail = "me@example.com", tapoPassword = "x"))
        store.saveDevices(if (withDevices) DEVICES else emptyList())
        store.saveAutomations(if (withDevices) AUTOMATIONS else emptyList())
        val vm = HomeViewModel(app)
        // The made-up devices don't answer. Wait for the app to give up on them, then fill in their states.
        val deadline = System.currentTimeMillis() + 30_000
        while (vm.checked.size < vm.devices.size && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(50)
        }
        shadowOf(Looper.getMainLooper()).idle()
        states.forEach { (id, s) -> vm.states[id] = s }
        compose.setContent {
            CompositionLocalProvider(LocalHourOverride provides hour) { HomeTheme { App(vm) } }
        }
        compose.waitForIdle()
        return vm
    }

    private fun shot(name: String) {
        compose.waitForIdle()
        captureScreenRoboImage("../docs/previews/$name.png")
    }

    @Test @Config(qualifiers = "+night")
    fun homeEvening() { show(19); shot("01-home-evening") }

    @Test @Config(qualifiers = "+night")
    fun homeDimming() {
        show(19)
        compose.onNode(hasContentDescription("Sofa lamp")).performTouchInput {
            down(Offset(width * 0.72f, height / 2f))
            moveBy(Offset(-(viewConfiguration.touchSlop + 1f), 0f))
            moveBy(Offset(-width * 0.25f, 0f))
        }
        shot("02-home-dimming")
    }

    @Test @Config(qualifiers = "+night")
    fun homeNight() { show(23, NIGHT); shot("03-home-night") }

    @Test
    fun homeMorningLight() { show(8, MORNING); shot("04-home-morning-light") }

    @Test @Config(qualifiers = "+night")
    fun automations() {
        show(21)
        compose.onNodeWithText("Automations").performClick()
        shot("05-automations")
    }

    @Test @Config(qualifiers = "+night")
    fun automationEditor() {
        show(19)
        compose.onNodeWithText("Automations").performClick()
        compose.waitForIdle()
        val fab = compose.onAllNodes(hasText("New") and hasClickAction())
        if (fab.fetchSemanticsNodes().isEmpty()) {
            println(compose.onAllNodes(isRoot()).onFirst().printToString(maxDepth = 30))
        }
        fab.onFirst().performClick()
        shot("06-automation-editor")
    }

    @Test
    fun setupLight() {
        show(14, MORNING)
        compose.onNodeWithText("Setup").performClick()
        shot("07-setup-light")
    }

    @Test @Config(qualifiers = "+night")
    fun emptyHome() { show(22, emptyMap(), withDevices = false); shot("08-home-empty") }

    private companion object {
        const val NOWHERE = "127.0.0.1"
        val DEVICES = listOf(
            Device(id = "sofa", name = "Sofa lamp", brand = Brand.HUE, address = NOWHERE, ref = "1", model = "LCA001"),
            Device(id = "ceiling", name = "Ceiling", brand = Brand.HUE, address = NOWHERE, ref = "2", model = "LCA001"),
            Device(id = "desk", name = "Desk lamp", brand = Brand.HUE, address = NOWHERE, ref = "3", model = "LWA001"),
            Device(id = "coffee", name = "Coffee machine", brand = Brand.TAPO, address = NOWHERE, model = "P110"),
            Device(id = "bedside", name = "Bedside", brand = Brand.TAPO, address = NOWHERE, model = "L530"),
            Device(id = "tv", name = "TV backlight", brand = Brand.GOVEE, address = NOWHERE, ref = "a", model = "H6199"),
            Device(id = "balcony", name = "Balcony strip", brand = Brand.GOVEE, address = NOWHERE, ref = "b", model = "H619A"),
        )
        val EVENING = mapOf(
            "sofa" to DeviceState(true, 72), "ceiling" to DeviceState(true, 100), "desk" to DeviceState(false, 60),
            "coffee" to DeviceState(false, null), "bedside" to DeviceState(true, 35), "tv" to DeviceState(true, 55),
        )
        val NIGHT = mapOf(
            "sofa" to DeviceState(false, 72), "ceiling" to DeviceState(false, 100), "desk" to DeviceState(false, 60),
            "coffee" to DeviceState(false, null), "bedside" to DeviceState(true, 12), "tv" to DeviceState(false, 55),
            "balcony" to DeviceState(false, 40),
        )
        val MORNING = mapOf(
            "sofa" to DeviceState(false, 72), "ceiling" to DeviceState(true, 85), "desk" to DeviceState(true, 100),
            "coffee" to DeviceState(true, null), "bedside" to DeviceState(false, 35), "tv" to DeviceState(false, 55),
            "balcony" to DeviceState(false, 40),
        )
        private val ALL = DEVICES.map { it.id }
        val AUTOMATIONS = listOf(
            Automation(id = "a1", name = "Rise and shine", hour = 7, minute = 0, deviceIds = listOf("ceiling", "desk", "coffee"), brightness = 80,
                lastRun = "Ran today at 07:00 · all 3 devices answered"),
            Automation(id = "a2", name = "Golden hour", hour = 19, minute = 30, days = emptySet(), deviceIds = listOf("sofa", "tv", "bedside"), brightness = 45),
            Automation(id = "a3", name = "Lights out", hour = 23, minute = 30, days = emptySet(), deviceIds = ALL, turnOn = false),
            Automation(id = "a4", name = "Weekend lie-in", hour = 9, minute = 30, days = setOf(6, 7), deviceIds = listOf("bedside"), brightness = 30, enabled = false),
        )
    }
}
