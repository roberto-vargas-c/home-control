package app.homecontrol.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.homecontrol.data.Brand
import app.homecontrol.data.Device

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(vm: HomeViewModel, modifier: Modifier, onOpenSetup: () -> Unit) {
    var editing by remember { mutableStateOf<Device?>(null) }
    var confirmRemove by remember { mutableStateOf<Device?>(null) }
    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp, 16.dp, 16.dp, 0.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("My home", style = MaterialTheme.typography.headlineMedium)
                if (vm.devices.isNotEmpty()) {
                    val onCount = vm.devices.count { vm.states[it.id]?.on == true }
                    Text(
                        if (onCount == 0) "Everything is off" else "$onCount of ${vm.devices.size} on",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (vm.devices.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(16.dp, 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton({ vm.allOn() }, Modifier.weight(1f), enabled = !vm.busy) { Text("All on") }
                FilledTonalButton({ vm.allOff() }, Modifier.weight(1f), enabled = !vm.busy) { Text("All off") }
            }
        }
        PullToRefreshBox(
            isRefreshing = vm.refreshing,
            onRefresh = { vm.refreshStates() },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (vm.devices.isEmpty()) {
                    item {
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("No devices yet", style = MaterialTheme.typography.titleMedium)
                                Text("Connect your Hue Bridge, Tapo plugs and bulbs, and Govee lights to control them here.")
                                OutlinedButton(onOpenSetup) { Text("Open Setup") }
                            }
                        }
                    }
                }
                Brand.entries.forEach { brand ->
                    val group = vm.devices.filter { it.brand == brand }
                    if (group.isNotEmpty()) {
                        item(key = "header-$brand") {
                            Text(
                                brand.label, style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        items(group, key = { it.id }) { d -> DeviceCard(vm, d, onEdit = { editing = d }) }
                    }
                }
                if (vm.devices.isNotEmpty()) {
                    item {
                        Text(
                            "Pull down to refresh. Tap a name to rename or remove a device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
    editing?.let { d ->
        var name by remember(d.id) { mutableStateOf(d.name) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Rename device") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Name") })
                    TextButton({ confirmRemove = d; editing = null }) {
                        Text("Remove device…", color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton({ vm.renameDevice(d, name.trim()); editing = null }, enabled = name.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton({ editing = null }) { Text("Cancel") } },
        )
    }
    confirmRemove?.let { d ->
        val used = vm.automations.count { d.id in it.deviceIds }
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text("Remove ${d.name}?") },
            text = {
                Text(
                    if (used == 0) "It disappears from Home Control. The device itself is not changed."
                    else "It is also taken out of $used automation(s). The device itself is not changed.",
                )
            },
            confirmButton = {
                TextButton({ vm.removeDevice(d); confirmRemove = null }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton({ confirmRemove = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun DeviceCard(vm: HomeViewModel, d: Device, onEdit: () -> Unit) {
    val state = vm.states[d.id]
    val on = state?.on ?: false
    val pending = vm.pending[d.id] == true
    val offline = state == null && vm.checked[d.id] == true
    // Plugs and on/off-only lights report no brightness. Govee reports it only if it answers.
    val dimmable = state?.brightness != null || (state == null && d.brand != Brand.TAPO)
    var brightness by remember(d.id, state?.brightness) { mutableFloatStateOf((state?.brightness ?: 100).toFloat()) }
    Card(
        Modifier.fillMaxWidth(),
        colors = if (on) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        else CardDefaults.cardColors(),
    ) {
        Column(Modifier.padding(16.dp, 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(d.name, style = MaterialTheme.typography.titleMedium)
                        IconButton(onEdit, Modifier.size(32.dp)) {
                            Icon(Icons.Filled.Edit, "Rename ${d.name}", Modifier.size(16.dp))
                        }
                    }
                    val status = when {
                        offline -> "Not answering"
                        state == null -> "Checking…"
                        !on -> "Off"
                        state.brightness != null -> "On · ${state.brightness}%"
                        else -> "On"
                    }
                    Text(
                        listOf(status, d.model).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (offline) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (pending) {
                    CircularProgressIndicator(Modifier.size(20.dp).padding(end = 4.dp), strokeWidth = 2.dp)
                }
                Box(Modifier.padding(start = 8.dp)) {
                    Switch(checked = on, onCheckedChange = { vm.toggle(d, it) })
                }
            }
            if (dimmable) {
                Slider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    onValueChangeFinished = { vm.setBrightness(d, brightness.toInt()) },
                    valueRange = 1f..100f,
                )
            }
        }
    }
}
