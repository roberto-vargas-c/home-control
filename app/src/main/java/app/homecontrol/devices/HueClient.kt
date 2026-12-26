package app.homecontrol.devices

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import app.homecontrol.data.DeviceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Philips Hue, talking straight to the Hue Bridge on your Wi-Fi (local API v1).
 * Pairing: press the round button on the bridge, then call [pair] within 30 seconds.
 */
object HueClient {

    /**
     * Finds bridges: first on the Wi-Fi itself (mDNS, works without internet),
     * then via Hue's online discovery service. Returns IPs.
     */
    suspend fun discover(context: Context): List<String> {
        val local = runCatching { discoverLocal(context) }.getOrDefault(emptyList())
        if (local.isNotEmpty()) return local
        return withContext(Dispatchers.IO) {
            val r = http("GET", "https://discovery.meethue.com/")
            if (r.code != 200) throw Exception("Hue discovery failed (HTTP ${r.code}). Enter the bridge IP by hand.")
            val arr = JSONArray(r.text)
            (0 until arr.length()).map { arr.getJSONObject(it).getString("internalipaddress") }
        }
    }

    /** Looks for "_hue._tcp" on the local network for a few seconds. */
    @Suppress("DEPRECATION")
    private suspend fun discoverLocal(context: Context, waitMs: Long = 4000): List<String> {
        val nsd = context.applicationContext.getSystemService(NsdManager::class.java)
        val found = java.util.Collections.synchronizedSet(linkedSetOf<String>())
        val listener = object : NsdManager.DiscoveryListener {
            override fun onServiceFound(info: NsdServiceInfo) {
                nsd.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(i: NsdServiceInfo, code: Int) {}
                    override fun onServiceResolved(i: NsdServiceInfo) {
                        i.host?.hostAddress?.takeIf { '.' in it }?.let { found.add(it) }
                    }
                })
            }
            override fun onServiceLost(info: NsdServiceInfo) {}
            override fun onDiscoveryStarted(type: String) {}
            override fun onDiscoveryStopped(type: String) {}
            override fun onStartDiscoveryFailed(type: String, code: Int) {}
            override fun onStopDiscoveryFailed(type: String, code: Int) {}
        }
        nsd.discoverServices("_hue._tcp", NsdManager.PROTOCOL_DNS_SD, listener)
        try {
            // Stop early once a bridge is resolved.
            val end = System.currentTimeMillis() + waitMs
            while (System.currentTimeMillis() < end && found.isEmpty()) delay(200)
        } finally {
            runCatching { nsd.stopServiceDiscovery(listener) }
        }
        return found.toList()
    }

    /** Returns the new API username (key) for this app. */
    fun pair(ip: String): String {
        val body = JSONObject().put("devicetype", "homecontrol#android").toString().toByteArray()
        val r = http("POST", "http://$ip/api", body, mapOf("Content-Type" to "application/json"))
        val first = JSONArray(r.text).getJSONObject(0)
        first.optJSONObject("success")?.let { return it.getString("username") }
        val err = first.optJSONObject("error")
        if (err?.optInt("type") == 101) throw Exception("Press the button on the Hue Bridge, then tap Pair again.")
        throw Exception("Hue pairing failed: ${err?.optString("description") ?: r.text}")
    }

    /** Light id -> name, plus model id. */
    fun lights(ip: String, user: String): List<Triple<String, String, String>> {
        val r = http("GET", "http://$ip/api/$user/lights")
        val trimmed = r.text.trim()
        if (trimmed.startsWith("[")) throw Exception("Hue: ${JSONArray(trimmed).getJSONObject(0)}")
        val obj = JSONObject(trimmed)
        return obj.keys().asSequence().map { id ->
            val l = obj.getJSONObject(id)
            Triple(id, l.optString("name", "Hue light $id"), l.optString("modelid"))
        }.toList()
    }

    fun setState(ip: String, user: String, lightId: String, on: Boolean, brightnessPct: Int?) {
        val state = JSONObject().put("on", on)
        if (on && brightnessPct != null) state.put("bri", (brightnessPct * 254 / 100).coerceIn(1, 254))
        val r = http(
            "PUT", "http://$ip/api/$user/lights/$lightId/state",
            state.toString().toByteArray(), mapOf("Content-Type" to "application/json"),
        )
        if (r.text.contains("\"error\"")) throw Exception("Hue: ${r.text}")
    }

    /** Returns the light's state, or null if unknown. Brightness is null for on/off-only lights and plugs. */
    fun getState(ip: String, user: String, lightId: String): DeviceState? {
        val r = http("GET", "http://$ip/api/$user/lights/$lightId", timeoutMs = 3000)
        val state = JSONObject(r.text).optJSONObject("state") ?: return null
        // A light that lost power still shows up, flagged as unreachable.
        if (state.has("reachable") && !state.getBoolean("reachable")) return null
        val bri = if (state.has("bri")) (state.getInt("bri") * 100 / 254).coerceIn(1, 100) else null
        return DeviceState(state.getBoolean("on"), bri)
    }
}
