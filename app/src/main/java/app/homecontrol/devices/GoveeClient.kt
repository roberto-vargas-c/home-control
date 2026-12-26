package app.homecontrol.devices

import android.content.Context
import android.net.wifi.WifiManager
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException

/**
 * Govee LAN API (UDP). Each device needs "LAN Control" switched on once in the
 * Govee Home app (device page > settings). Not every Govee model supports it.
 */
object GoveeClient {
    private const val MULTICAST = "239.255.255.250"
    private const val SCAN_PORT = 4001
    private const val LISTEN_PORT = 4002
    private const val CONTROL_PORT = 4003

    data class Found(val ip: String, val deviceId: String, val sku: String)

    /** Devices always answer on port 4002, so only one scan or status check can listen at a time. */
    private val listenLock = Any()

    private fun listenSocket() = DatagramSocket(null).apply {
        reuseAddress = true
        bind(InetSocketAddress(LISTEN_PORT))
        soTimeout = 300
    }

    fun scan(context: Context, waitMs: Int = 3000): List<Found> = synchronized(listenLock) {
        val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val lock = wifi.createMulticastLock("govee-scan").apply { setReferenceCounted(false); acquire() }
        val socket = try { listenSocket() } catch (e: Exception) {
            lock.release()
            throw Exception("Govee scan: could not listen on port $LISTEN_PORT (${e.message})")
        }
        try {
            val msg = """{"msg":{"cmd":"scan","data":{"account_topic":"reserve"}}}""".toByteArray()
            socket.send(DatagramPacket(msg, msg.size, InetAddress.getByName(MULTICAST), SCAN_PORT))
            val found = linkedMapOf<String, Found>()
            val buf = ByteArray(2048)
            val deadline = System.currentTimeMillis() + waitMs
            while (System.currentTimeMillis() < deadline) {
                val p = DatagramPacket(buf, buf.size)
                try { socket.receive(p) } catch (_: SocketTimeoutException) { continue }
                val data = runCatching {
                    JSONObject(String(p.data, 0, p.length)).getJSONObject("msg").getJSONObject("data")
                }.getOrNull() ?: continue
                val ip = data.optString("ip").takeIf { it.isNotEmpty() } ?: p.address.hostAddress ?: continue
                found[ip] = Found(ip, data.optString("device"), data.optString("sku"))
            }
            found.values.toList()
        } finally {
            socket.close()
            lock.release()
        }
    }

    /**
     * Asks a device for its state ("devStatus"). Returns null when it doesn't answer in time,
     * which usually means it is offline or LAN Control is off.
     */
    fun status(ip: String, waitMs: Int = 1500): app.homecontrol.data.DeviceState? = synchronized(listenLock) {
        listenSocket().use { socket ->
            send(ip, """{"msg":{"cmd":"devStatus","data":{}}}""")
            val buf = ByteArray(2048)
            val deadline = System.currentTimeMillis() + waitMs
            while (System.currentTimeMillis() < deadline) {
                val p = DatagramPacket(buf, buf.size)
                try { socket.receive(p) } catch (_: SocketTimeoutException) { continue }
                if (p.address.hostAddress != ip) continue
                val msg = runCatching { JSONObject(String(p.data, 0, p.length)).getJSONObject("msg") }.getOrNull() ?: continue
                if (msg.optString("cmd") != "devStatus") continue
                val data = msg.optJSONObject("data") ?: continue
                return@synchronized app.homecontrol.data.DeviceState(
                    on = data.optInt("onOff") == 1,
                    brightness = if (data.has("brightness")) data.optInt("brightness").coerceIn(1, 100) else null,
                )
            }
            null
        }
    }

    fun setState(ip: String, on: Boolean, brightnessPct: Int?) {
        send(ip, """{"msg":{"cmd":"turn","data":{"value":${if (on) 1 else 0}}}}""")
        if (on && brightnessPct != null) {
            Thread.sleep(150)
            send(ip, """{"msg":{"cmd":"brightness","data":{"value":${brightnessPct.coerceIn(1, 100)}}}}""")
        }
    }

    private fun send(ip: String, json: String) {
        DatagramSocket().use { s ->
            val b = json.toByteArray()
            s.send(DatagramPacket(b, b.size, InetAddress.getByName(ip), CONTROL_PORT))
        }
    }
}
