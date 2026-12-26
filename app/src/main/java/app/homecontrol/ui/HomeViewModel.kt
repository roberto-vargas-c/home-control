package app.homecontrol.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.homecontrol.automation.Runner
import app.homecontrol.automation.Scheduler
import app.homecontrol.data.Automation
import app.homecontrol.data.Brand
import app.homecontrol.data.Device
import app.homecontrol.data.DeviceState
import app.homecontrol.data.Settings
import app.homecontrol.data.Store
import app.homecontrol.devices.DeviceController
import app.homecontrol.devices.GoveeClient
import app.homecontrol.devices.HueClient
import app.homecontrol.devices.TapoClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx get() = getApplication<Application>()
    private val store = Store(app)
    private val controller = DeviceController(app)

    var devices by mutableStateOf(store.devices()); private set
    var automations by mutableStateOf(store.automations()); private set
    var settings by mutableStateOf(store.settings()); private set
    var message by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false); private set
    var refreshing by mutableStateOf(false); private set

    /** Last known state per device id. A missing entry means the device didn't answer. */
    val states = mutableStateMapOf<String, DeviceState>()

    /** Device ids with a command on its way, so the card can show it is working. */
    val pending = mutableStateMapOf<String, Boolean>()

    /** Device ids that were asked for their state at least once (to tell "checking" from "offline"). */
    val checked = mutableStateMapOf<String, Boolean>()

    init { refreshStates() }

    private fun task(block: suspend () -> Unit) = viewModelScope.launch {
        busy = true
        try { block() } catch (e: Exception) { message = e.message ?: e.toString() } finally { busy = false }
    }

    // ---- Devices -------------------------------------------------------

    private var refreshJob: Job? = null

    fun refreshStates() {
        if (refreshJob?.isActive == true) return
        refreshJob = viewModelScope.launch {
            refreshing = true
            try {
                devices.map { d ->
                    launch {
                        val s = controller.state(d)
                        if (s != null) states[d.id] = s else states.remove(d.id)
                        checked[d.id] = true
                    }
                }.joinAll()
            } finally { refreshing = false }
        }
    }

    /** Shows the change right away and puts the old state back if the device refuses it. */
    private fun command(d: Device, on: Boolean, brightness: Int?) = viewModelScope.launch {
        val before = states[d.id]
        states[d.id] = DeviceState(on, brightness ?: before?.brightness)
        pending[d.id] = true
        try {
            controller.set(d, on, brightness)
        } catch (e: Exception) {
            if (before != null) states[d.id] = before else states.remove(d.id)
            message = "${d.name}: ${e.message ?: "no answer"}"
        } finally {
            pending.remove(d.id)
        }
    }

    fun toggle(d: Device, on: Boolean) = command(d, on, if (on) states[d.id]?.brightness else null)

    fun setBrightness(d: Device, pct: Int) = command(d, true, pct)

    fun allOff() = setAll(false)
    fun allOn() = setAll(true)

    private fun setAll(on: Boolean) = task {
        val list = devices
        list.forEach { pending[it.id] = true }
        try {
            val failed = controller.setMany(list, on, null)
            list.filter { it !in failed }.forEach { d -> states[d.id] = DeviceState(on, states[d.id]?.brightness) }
            message = if (failed.isEmpty()) null
            else "Didn't answer: " + failed.keys.joinToString { it.name }
        } finally {
            list.forEach { pending.remove(it.id) }
        }
    }

    fun removeDevice(d: Device) {
        store.deleteDevice(d.id)
        states.remove(d.id)
        reload()
    }

    fun renameDevice(d: Device, name: String) {
        if (name.isBlank()) return
        devices = devices.map { if (it.id == d.id) it.copy(name = name) else it }
        store.saveDevices(devices)
    }

    private fun addDevices(new: List<Device>) {
        // Same brand + address + ref means it is already known.
        val known = devices.map { Triple(it.brand, it.address, it.ref) }.toSet()
        val fresh = new.filter { Triple(it.brand, it.address, it.ref) !in known }
        devices = devices + fresh
        store.saveDevices(devices)
        message = if (fresh.isEmpty()) "No new devices found." else "Added ${fresh.size} device(s)."
        refreshStates()
    }

    // ---- Setup ---------------------------------------------------------

    fun saveSettings(s: Settings) { settings = s; store.saveSettings(s) }

    fun findHueBridge() = task {
        val ips = HueClient.discover(ctx)
        if (ips.isEmpty()) throw Exception("No Hue Bridge found. Enter its IP (Hue app > Settings > My Hue system).")
        saveSettings(settings.copy(hueBridgeIp = ips.first()))
        message = "Found Hue Bridge at ${ips.first()}"
    }

    fun pairHue() = task {
        val ip = settings.hueBridgeIp.trim()
        if (ip.isEmpty()) throw Exception("Enter or find the bridge IP first.")
        val user = withContext(Dispatchers.IO) { HueClient.pair(ip) }
        saveSettings(settings.copy(hueBridgeIp = ip, hueUsername = user))
        importHue()
    }

    fun importHueLights() = task { importHue() }

    private suspend fun importHue() {
        val s = settings
        if (s.hueUsername.isEmpty()) throw Exception("Pair with the Hue Bridge first.")
        val lights = withContext(Dispatchers.IO) { HueClient.lights(s.hueBridgeIp, s.hueUsername) }
        // If the bridge got a new IP, move the known lights over instead of adding them twice.
        val moved = devices.map { d ->
            if (d.brand == Brand.HUE && d.address != s.hueBridgeIp) d.copy(address = s.hueBridgeIp) else d
        }
        if (moved != devices) { devices = moved; store.saveDevices(moved) }
        addDevices(lights.map { (id, name, model) -> Device(name = name, brand = Brand.HUE, address = s.hueBridgeIp, ref = id, model = model) })
    }

    fun addTapo(ip: String, name: String) = task {
        val s = settings
        val addr = ip.trim()
        if (s.tapoEmail.isBlank() || s.tapoPassword.isBlank()) throw Exception("Save your Tapo email and password first.")
        if (!IP_PATTERN.matches(addr)) throw Exception("\"$addr\" doesn't look like an IP address, such as 192.168.1.42.")
        val info = withContext(Dispatchers.IO) { TapoClient.of(addr, s.tapoEmail, s.tapoPassword).info() }
        addDevices(listOf(Device(name = name.trim().ifBlank { info.nickname }, brand = Brand.TAPO, address = addr, model = info.model)))
    }

    fun scanGovee() = task {
        val found = withContext(Dispatchers.IO) { GoveeClient.scan(ctx) }
        if (found.isEmpty()) throw Exception("No Govee devices answered. Turn on LAN Control for each device in the Govee Home app.")
        // A Govee device that got a new IP keeps its name and automations.
        val byRef = found.associateBy { it.deviceId }
        val moved = devices.map { d ->
            val f = byRef[d.ref]
            if (d.brand == Brand.GOVEE && f != null && f.ip != d.address) d.copy(address = f.ip) else d
        }
        if (moved != devices) { devices = moved; store.saveDevices(moved) }
        addDevices(found.map { Device(name = "Govee ${it.sku}", brand = Brand.GOVEE, address = it.ip, ref = it.deviceId, model = it.sku) })
    }

    // ---- Automations ---------------------------------------------------

    fun saveAutomation(a: Automation) {
        store.upsertAutomation(a)
        automations = store.automations()
        automations.firstOrNull { it.id == a.id }?.let { Scheduler.schedule(ctx, it) }
    }

    fun setEnabled(a: Automation, enabled: Boolean) = saveAutomation(a.copy(enabled = enabled))

    fun duplicateAutomation(a: Automation) =
        saveAutomation(a.copy(id = java.util.UUID.randomUUID().toString(), name = "${a.name} (copy)", enabled = false, lastRun = ""))

    fun deleteAutomation(a: Automation) {
        Scheduler.cancel(ctx, a.id)
        store.deleteAutomation(a.id)
        automations = store.automations()
    }

    fun runNow(a: Automation) = task {
        message = Runner.run(ctx, a)
        automations = store.automations()
        refreshStates()
    }

    fun reload() {
        automations = store.automations()
        devices = store.devices()
    }

    private companion object {
        val IP_PATTERN = Regex("""^((25[0-5]|2[0-4]\d|1?\d?\d)\.){3}(25[0-5]|2[0-4]\d|1?\d?\d)$""")
    }
}
