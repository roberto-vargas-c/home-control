package app.homecontrol.tile

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import app.homecontrol.data.Store
import app.homecontrol.devices.DeviceController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Quick Settings tile: "All off" from the notification shade, without opening the app. */
class AllOffTileService : TileService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onStartListening() {
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "All lights off"
            updateTile()
        }
    }

    override fun onClick() {
        val tile = qsTile ?: return
        tile.state = Tile.STATE_ACTIVE
        tile.label = "Turning off…"
        tile.updateTile()
        scope.launch {
            val devices = Store(applicationContext).devices()
            val failed = DeviceController(applicationContext).setMany(devices, false, null)
            qsTile?.apply {
                state = Tile.STATE_INACTIVE
                label = if (failed.isEmpty()) "All lights off" else "${failed.size} didn't answer"
                updateTile()
            }
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
