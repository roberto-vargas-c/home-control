package app.homecontrol.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.homecontrol.automation.Scheduler
import app.homecontrol.data.Automation
import java.time.Duration
import java.time.ZonedDateTime

private val DAY_LABELS = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")

@Composable
fun AutomationsScreen(vm: HomeViewModel, modifier: Modifier) {
    var editing by remember { mutableStateOf<Automation?>(null) }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 20.dp, 16.dp, 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                val active = vm.automations.filter { it.enabled }
                val soonest = active.mapNotNull { a -> Scheduler.nextRun(a)?.let { a to it } }.minByOrNull { it.second.toEpochSecond() }
                ScreenTitle(
                    "Automations",
                    when {
                        vm.automations.isEmpty() -> "Let your home look after itself."
                        soonest == null -> "All paused for now."
                        else -> "Next up: ${soonest.first.name} ${untilText(soonest.second)}"
                    },
                )
            }
            if (vm.automations.isEmpty()) {
                item {
                    Text(
                        "Start from one of these",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                    )
                }
                items(TEMPLATES) { t ->
                    val example = t(emptyList())
                    TemplateCard(example) { editing = t(vm.devices.map { it.id }) }
                }
            }
            items(vm.automations.sortedBy { it.hour * 60 + it.minute }, key = { it.id }) { a ->
                AutomationCard(vm, a, onEdit = { editing = a })
            }
        }
        ExtendedFloatingActionButton(
            onClick = {
                editing = Automation(
                    name = "Morning lights", hour = 7, minute = 0,
                    deviceIds = vm.devices.map { it.id }, brightness = 80,
                )
            },
            icon = { Icon(Icons.Filled.Add, null) },
            text = { Text("New") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
    editing?.let { a ->
        AutomationEditor(
            vm, a,
            onDismiss = { editing = null },
            onSave = { vm.saveAutomation(it); editing = null },
            onDelete = { vm.deleteAutomation(a); editing = null },
        )
    }
}

/** The big title used at the top of the Automations and Setup tabs. */
@Composable
fun ScreenTitle(title: String, subtitle: String) {
    Column(Modifier.padding(start = 4.dp, bottom = 4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The time of day as a small sky badge: a sun by day, a moon at night. */
@Composable
private fun SkyBadge(hour: Int, modifier: Modifier = Modifier, dimmed: Boolean = false) {
    val sky = skyAt(hour)
    Box(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(sky.top, sky.bottom)))
            .then(if (dimmed) Modifier.background(Color.Black.copy(alpha = 0.35f)) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(
            if (sky.night || hour >= 19) Glyph.MOON else Glyph.SUN,
            if (sky.night || hour >= 19) Color(0xFFFFF4CC) else Color(0xFFFFF8E1),
            Modifier.size(IconSize.Medium),
        )
    }
}

@Composable
private fun TemplateCard(example: Automation, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SkyBadge(example.hour, Modifier.size(52.dp))
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(example.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "%02d:%02d · %s · %s".format(example.hour, example.minute, daysText(example.days), actionText(example)),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.Filled.Add, "Use ${example.name}", tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun AutomationCard(vm: HomeViewModel, a: Automation, onEdit: () -> Unit) {
    val next = Scheduler.nextRun(a)
    val count = a.deviceIds.count { id -> vm.devices.any { it.id == id } }
    val bg by animateColorAsState(
        if (a.enabled) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "cardBg",
    )
    val faded = if (a.enabled) 1f else 0.55f
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(bg)
            .clickable(onClick = onEdit).padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SkyBadge(a.hour, Modifier.size(56.dp), dimmed = !a.enabled)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(
                    "%02d:%02d".format(a.hour, a.minute),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = faded),
                )
                Text(
                    a.name, style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = faded),
                )
            }
            Switch(a.enabled, { vm.setEnabled(a, it) })
        }
        Row(
            Modifier.padding(top = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayDots(a.days, Modifier.weight(1f))
            Pill(
                actionText(a),
                if (a.turnOn) Glow.Lamp.fill else MaterialTheme.colorScheme.secondaryContainer,
                if (a.turnOn) Glow.Lamp.content else MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Text(
            buildList {
                add(if (count == 1) "1 device" else "$count devices")
                if (a.enabled && next != null) add("runs ${untilText(next)}")
                if (!a.enabled) add("paused")
            }.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = if (a.enabled && next != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
        if (a.lastRun.isNotBlank()) {
            Text(
                a.lastRun, style = MaterialTheme.typography.bodySmall,
                color = if (a.lastRun.contains("problems") || a.lastRun.startsWith("Not run"))
                    MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (count == 0) {
            Text(
                "Its devices were removed. Tap to pick new ones.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
            )
        }
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton({ vm.runNow(a) }, enabled = !vm.busy, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Icon(Icons.Filled.PlayArrow, null, Modifier.size(IconSize.Small))
                Text(" Run now")
            }
            TextButton({ vm.duplicateAutomation(a) }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Duplicate") }
        }
    }
}

/** M T W T F S S, with the chosen days lit. */
@Composable
private fun DayDots(days: Set<Int>, modifier: Modifier = Modifier) {
    val every = days.isEmpty()
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        DAY_LABELS.forEachIndexed { i, label ->
            val active = every || (i + 1) in days
            Box(
                Modifier.size(24.dp).clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.secondary else Color.Transparent)
                    .border(1.dp, if (active) Color.Transparent else MaterialTheme.colorScheme.outlineVariant, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label.take(1),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun Pill(text: String, bg: Color, fg: Color) {
    Text(
        text, style = MaterialTheme.typography.labelMedium, color = fg,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

/** Starting points for new automations, given the ids of all devices. */
private val TEMPLATES: List<(List<String>) -> Automation> = listOf(
    { ids -> Automation(name = "Rise and shine", hour = 7, minute = 0, deviceIds = ids, brightness = 80) },
    { ids -> Automation(name = "Golden hour", hour = 19, minute = 0, days = emptySet(), deviceIds = ids, brightness = 45) },
    { ids -> Automation(name = "Lights out", hour = 23, minute = 30, days = emptySet(), deviceIds = ids, turnOn = false) },
)

private fun actionText(a: Automation) = if (a.turnOn) "On · ${a.brightness}%" else "Off"

private fun daysText(days: Set<Int>) = when {
    days.isEmpty() || days.size == 7 -> "Every day"
    days == setOf(1, 2, 3, 4, 5) -> "Weekdays"
    days == setOf(6, 7) -> "Weekends"
    else -> days.sorted().joinToString(" ") { DAY_LABELS[it - 1] }
}

/** "in 25 min", "in 3 h 10 min", "tomorrow at 07:00", "Sat at 07:00". */
private fun untilText(at: ZonedDateTime, now: ZonedDateTime = ZonedDateTime.now()): String {
    val mins = Duration.between(now, at).toMinutes().coerceAtLeast(0)
    val time = "%02d:%02d".format(at.hour, at.minute)
    return when {
        mins < 1 -> "any moment"
        mins < 60 -> "in $mins min"
        mins < 12 * 60 -> if (mins % 60 == 0L) "in ${mins / 60} h" else "in ${mins / 60} h ${mins % 60} min"
        at.toLocalDate() == now.toLocalDate() -> "today at $time"
        at.toLocalDate() == now.toLocalDate().plusDays(1) -> "tomorrow at $time"
        else -> "${DAY_LABELS[at.dayOfWeek.value - 1]} at $time"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AutomationEditor(
    vm: HomeViewModel,
    initial: Automation,
    onDismiss: () -> Unit,
    onSave: (Automation) -> Unit,
    onDelete: () -> Unit,
) {
    val view = LocalView.current
    val isNew = vm.automations.none { it.id == initial.id }
    var name by remember { mutableStateOf(initial.name) }
    var hour by remember { mutableIntStateOf(initial.hour) }
    var minute by remember { mutableIntStateOf(initial.minute) }
    var days by remember { mutableStateOf(initial.days) }
    var deviceIds by remember { mutableStateOf(initial.deviceIds.toSet()) }
    var turnOn by remember { mutableStateOf(initial.turnOn) }
    var brightness by remember { mutableFloatStateOf(initial.brightness.toFloat()) }
    var pickingTime by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(if (isNew) "New automation" else "Edit automation", style = MaterialTheme.typography.headlineSmall)

            // The time, big, on its own little sky.
            val sky = skyAt(hour)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.horizontalGradient(listOf(sky.top, sky.bottom)))
                    .clickable { pickingTime = true }.padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "%02d:%02d".format(hour, minute),
                        style = MaterialTheme.typography.displaySmall, color = sky.content,
                    )
                    Text("Tap to change the time", style = MaterialTheme.typography.labelMedium, color = sky.content.copy(alpha = 0.75f))
                }
                GlyphIcon(
                    if (sky.night || hour >= 19) Glyph.MOON else Glyph.SUN,
                    sky.content.copy(alpha = 0.9f), Modifier.size(44.dp),
                )
            }

            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            EditorLabel("Repeat", daysText(days))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                DAY_LABELS.forEachIndexed { i, label ->
                    val day = i + 1
                    val selected = days.isEmpty() || day in days
                    val bg by animateColorAsState(
                        if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        label = "day",
                    )
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(bg).clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            // Empty means every day, so the first tap from "every day" picks out one day less.
                            val current = if (days.isEmpty()) (1..7).toSet() else days
                            val updated = if (day in current) current - day else current + day
                            days = if (updated.size == 7) emptySet() else updated
                        },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label.take(1), style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(days.isEmpty(), { days = emptySet() }, { Text("Every day") })
                FilterChip(days == setOf(1, 2, 3, 4, 5), { days = setOf(1, 2, 3, 4, 5) }, { Text("Weekdays") })
                FilterChip(days == setOf(6, 7), { days = setOf(6, 7) }, { Text("Weekends") })
            }

            EditorLabel("Do this", null)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionChoice("Turn on", Glyph.SUN, turnOn, Glow.Lamp.fill, Glow.Lamp.content, Modifier.weight(1f)) { turnOn = true }
                ActionChoice("Turn off", Glyph.MOON, !turnOn, Color(0xFF302B63), Color.White, Modifier.weight(1f)) { turnOn = false }
            }
            AnimatedVisibility(turnOn) {
                Column {
                    EditorLabel("Brightness", "${brightness.toInt()}%")
                    Slider(brightness, { brightness = it }, valueRange = 1f..100f)
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { EditorLabel("Devices", "${deviceIds.size} picked") }
                TextButton({ deviceIds = vm.devices.map { it.id }.toSet() }) { Text("All") }
                TextButton({ deviceIds = emptySet() }) { Text("None") }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                vm.devices.forEach { d ->
                    val selected = d.id in deviceIds
                    FilterChip(
                        selected,
                        { deviceIds = if (selected) deviceIds - d.id else deviceIds + d.id },
                        { Text(d.name) },
                        leadingIcon = {
                            GlyphIcon(
                                d.glyph(),
                                if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                Modifier.size(16.dp),
                            )
                        },
                    )
                }
            }
            if (vm.devices.isEmpty()) {
                Text("Add devices in Setup first.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            Button(
                enabled = name.isNotBlank() && deviceIds.isNotEmpty(),
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onSave(
                        initial.copy(
                            name = name.trim(), hour = hour, minute = minute, days = days,
                            deviceIds = vm.devices.map { it.id }.filter { it in deviceIds },
                            turnOn = turnOn, brightness = brightness.toInt(), enabled = true,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(if (isNew) "Save automation" else "Save changes") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onDismiss) { Text("Cancel") }
                if (!isNew) {
                    TextButton(onDelete) { Text("Delete automation", color = MaterialTheme.colorScheme.error) }
                }
            }
        }
    }

    if (pickingTime) {
        val state = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickingTime = false },
            text = { TimePicker(state) },
            confirmButton = {
                TextButton({ hour = state.hour; minute = state.minute; pickingTime = false }) { Text("OK") }
            },
            dismissButton = { TextButton({ pickingTime = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EditorLabel(title: String, value: String?) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (value != null) {
            Spacer(Modifier.width(8.dp))
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ActionChoice(
    label: String, glyph: Glyph, selected: Boolean, bg: Color, fg: Color,
    modifier: Modifier = Modifier, onClick: () -> Unit,
) {
    val container by animateColorAsState(if (selected) bg else MaterialTheme.colorScheme.surfaceContainerHighest, label = "action")
    val content by animateColorAsState(if (selected) fg else MaterialTheme.colorScheme.onSurfaceVariant, label = "actionFg")
    Row(
        modifier.height(60.dp).clip(RoundedCornerShape(20.dp)).background(container).clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        GlyphIcon(glyph, content, Modifier.size(IconSize.Medium))
        Spacer(Modifier.width(10.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, color = content)
    }
}
