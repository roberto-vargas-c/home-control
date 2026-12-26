package app.homecontrol.automation

import android.content.Context
import app.homecontrol.data.Automation
import app.homecontrol.data.Store
import app.homecontrol.devices.DeviceController
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object Runner {
    /** Runs an automation now, retrying once (Wi-Fi can take a moment to wake). Records the result. */
    suspend fun run(context: Context, a: Automation): String {
        val store = Store(context)
        val devices = store.devices().filter { it.id in a.deviceIds }
        val controller = DeviceController(context)
        if (devices.isEmpty()) {
            val result = "Not run: its devices were removed. Edit it to pick devices."
            store.updateAutomation(a.id) { it.copy(lastRun = result) }
            return result
        }
        val brightness = if (a.turnOn) a.brightness else null
        var failed = controller.setMany(devices, a.turnOn, brightness)
        // Wi-Fi can take a few seconds to come back after the phone wakes, so retry the failures twice.
        for (wait in listOf(3000L, 5000L)) {
            if (failed.isEmpty()) break
            delay(wait)
            failed = controller.setMany(failed.keys.toList(), a.turnOn, brightness)
        }
        val time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEE HH:mm"))
        val result = if (failed.isEmpty()) "Ran $time ✓"
        else "Ran $time, problems: ${failed.entries.joinToString("; ") { "${it.key.name}: ${it.value}" }}"
        store.updateAutomation(a.id) { it.copy(lastRun = result) }
        return result
    }
}
