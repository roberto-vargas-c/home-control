package app.homecontrol.data

import android.content.Context
import org.json.JSONArray

/** Everything is kept on the phone, in the app's private storage. Nothing goes to a cloud. */
class Store(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("home", Context.MODE_PRIVATE)

    fun devices(): List<Device> = readArray("devices").mapNotNull { runCatching { Device.fromJson(it) }.getOrNull() }
    fun saveDevices(list: List<Device>) = writeArray("devices", list.map { it.toJson() })

    fun automations(): List<Automation> =
        readArray("automations").mapNotNull { runCatching { Automation.fromJson(it) }.getOrNull() }
    fun saveAutomations(list: List<Automation>) = writeArray("automations", list.map { it.toJson() })

    /**
     * Read-modify-write on the stored list, so an alarm that records "last run" in the background
     * and the screen saving an edit can't overwrite each other's changes.
     */
    fun updateAutomation(id: String, change: (Automation) -> Automation) = synchronized(LOCK) {
        saveAutomations(automations().map { if (it.id == id) change(it) else it })
    }

    /** Adds the automation, or replaces the stored one with the same id (keeping its last-run note). */
    fun upsertAutomation(a: Automation) = synchronized(LOCK) {
        val list = automations()
        val old = list.firstOrNull { it.id == a.id }
        val merged = a.copy(lastRun = old?.lastRun?.ifBlank { a.lastRun } ?: a.lastRun)
        saveAutomations(if (old == null) list + merged else list.map { if (it.id == a.id) merged else it })
    }

    fun deleteAutomation(id: String) = synchronized(LOCK) {
        saveAutomations(automations().filterNot { it.id == id })
    }

    /** Removes a device and drops it from every automation that used it. */
    fun deleteDevice(id: String) = synchronized(LOCK) {
        saveDevices(devices().filterNot { it.id == id })
        saveAutomations(automations().map { a -> a.copy(deviceIds = a.deviceIds - id) })
    }

    fun settings() = Settings(
        hueBridgeIp = prefs.getString("hueBridgeIp", "")!!,
        hueUsername = prefs.getString("hueUsername", "")!!,
        tapoEmail = prefs.getString("tapoEmail", "")!!,
        tapoPassword = prefs.getString("tapoPassword", "")!!,
    )

    fun saveSettings(s: Settings) = prefs.edit()
        .putString("hueBridgeIp", s.hueBridgeIp)
        .putString("hueUsername", s.hueUsername)
        .putString("tapoEmail", s.tapoEmail)
        .putString("tapoPassword", s.tapoPassword)
        .apply()

    private companion object { val LOCK = Any() }

    /** A damaged entry is skipped instead of crashing the whole app on start. */
    private fun readArray(key: String): List<org.json.JSONObject> = runCatching {
        JSONArray(prefs.getString(key, "[]")).let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
    }.getOrDefault(emptyList())

    private fun writeArray(key: String, items: List<org.json.JSONObject>) =
        prefs.edit().putString(key, JSONArray(items).toString()).commit()
}
