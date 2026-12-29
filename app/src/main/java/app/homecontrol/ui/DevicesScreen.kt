package app.homecontrol.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.homecontrol.data.Brand
import app.homecontrol.data.Device
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(vm: HomeViewModel, modifier: Modifier, onOpenSetup: () -> Unit) {
    var editing by remember { mutableStateOf<Device?>(null) }
    var confirmRemove by remember { mutableStateOf<Device?>(null) }
    var celebrate by remember { mutableIntStateOf(0) }
    val view = LocalView.current

    PullToRefreshBox(
        isRefreshing = vm.refreshing,
        onRefresh = { vm.refreshStates() },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(156.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
                HomeHero(
                    vm, celebrate,
                    onAllOn = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        celebrate++
                        vm.allOn()
                    },
                    onAllOff = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        vm.allOff()
                    },
                )
            }
            if (vm.devices.isEmpty()) {
                item(key = "empty", span = { GridItemSpan(maxLineSpan) }) { EmptyHome(onOpenSetup) }
            }
            Brand.entries.forEach { brand ->
                val group = vm.devices.filter { it.brand == brand }
                if (group.isNotEmpty()) {
                    item(key = "header-$brand", span = { GridItemSpan(maxLineSpan) }) {
                        val lit = group.count { vm.states[it.id]?.on == true }
                        Row(Modifier.padding(start = 4.dp, top = 8.dp), verticalAlignment = Alignment.Bottom) {
                            Text(brand.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Text(
                                if (lit == 0) "all resting" else "$lit lit",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    items(group, key = { it.id }) { d -> DeviceTile(vm, d, onEdit = { editing = d }) }
                }
            }
            if (vm.devices.isNotEmpty()) {
                item(key = "hint", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Tap a tile to switch it · slide sideways to dim · hold for brightness, name and more",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }

    editing?.let { d ->
        DeviceSheet(
            vm, d,
            onDismiss = { editing = null },
            onRemove = { confirmRemove = d; editing = null },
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

/** The sky card at the top: greeting, how lit the home is, and the two big switches. */
@Composable
private fun HomeHero(vm: HomeViewModel, celebrate: Int, onAllOn: () -> Unit, onAllOff: () -> Unit) {
    val hour = currentHour()
    val sky = remember(hour) { skyAt(hour) }
    val total = vm.devices.size
    val lit = vm.devices.count { vm.states[it.id]?.on == true }
    val fraction by animateFloatAsState(
        if (total == 0) 0f else lit / total.toFloat(), tween(700, easing = FastOutSlowInEasing), label = "litFraction",
    )
    // The breathing orb and twinkling stars are decoration: they stay still when the phone asks for less motion.
    val still = reduceMotion()
    val loops = rememberInfiniteTransition(label = "hero")
    val breatheAnim by loops.animateFloat(
        0.94f, 1.06f, infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "breathe",
    )
    val twinkleAnim by loops.animateFloat(
        0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "twinkle",
    )
    val breathe = if (still) 1f else breatheAnim
    val twinkle = if (still) 0.3f else twinkleAnim
    val silent = vm.devices.count { vm.states[it.id] == null && vm.checked[it.id] == true }
    val burst = remember { Animatable(1f) }
    LaunchedEffect(celebrate) {
        if (celebrate > 0 && !still) {
            burst.snapTo(0f)
            burst.animateTo(1f, tween(1100, easing = FastOutSlowInEasing))
        }
    }
    val headline = when {
        total == 0 -> "Welcome home"
        lit == 0 -> "Everything's resting"
        lit == total -> "All aglow"
        lit == 1 -> "1 light glowing"
        else -> "$lit lights glowing"
    }

    Box(
        Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(32.dp))
            .background(Brush.verticalGradient(listOf(sky.top, sky.bottom))),
    ) {
        Canvas(Modifier.matchParentSize()) {
            if (sky.night) {
                STARS.forEachIndexed { i, (x, y) ->
                    val phase = ((twinkle + i * 0.137f) % 1f)
                    val a = 0.25f + 0.75f * (0.5f + 0.5f * sin(phase * 2 * PI).toFloat())
                    drawTwinkle(Offset(x * size.width, y * size.height), (3 + (i % 3) * 1.5f).dp.toPx(), Color.White.copy(alpha = a * 0.8f))
                }
            }
            val center = Offset(size.width - 76.dp.toPx(), 78.dp.toPx())
            val r = 34.dp.toPx()
            // The orb: dim and pale when everything is off, a warm sun when everything is on.
            val haloR = r * (1.6f + 1.6f * fraction) * breathe
            drawCircle(
                Brush.radialGradient(
                    listOf(Glow.Lamp.halo.copy(alpha = 0.15f + 0.6f * fraction), Color.Transparent),
                    center = center, radius = haloR,
                ),
                radius = haloR, center = center,
            )
            drawCircle(
                Brush.radialGradient(
                    listOf(
                        lerpColor(Color(0xFFE8E4F0), Glow.Lamp.halo, fraction),
                        lerpColor(Color(0xFFB8B2C8), Glow.Lamp.base, fraction),
                    ),
                    center = center - Offset(r * 0.3f, r * 0.3f), radius = r * 1.4f,
                ),
                radius = r, center = center,
            )
            if (burst.value < 1f) {
                val p = burst.value
                for (i in 0 until 14) {
                    val a = i * 2 * PI / 14 + p * 0.6
                    val dist = r * (1.2f + 2.8f * p)
                    drawTwinkle(
                        center + Offset((cos(a) * dist).toFloat(), (sin(a) * dist).toFloat()),
                        (7f * (1f - p) + 2f).dp.toPx(),
                        (if (i % 2 == 0) Glow.Lamp.halo else Glow.Lamp.fill).copy(alpha = 1f - p),
                    )
                }
            }
        }
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text(sky.greeting, style = MaterialTheme.typography.labelLarge, color = sky.content.copy(alpha = 0.75f))
            Text(
                headline, style = MaterialTheme.typography.headlineMedium, color = sky.content,
                modifier = Modifier.padding(end = 120.dp, top = 2.dp),
            )
            if (total > 0) {
                // Says how fresh the picture is: still asking, or who isn't answering.
                Text(
                    when {
                        vm.refreshing -> "Checking on your home…"
                        silent == 1 -> "$lit of $total on · 1 not answering"
                        silent > 1 -> "$lit of $total on · $silent not answering"
                        else -> "$lit of $total on"
                    },
                    style = MaterialTheme.typography.bodyMedium, color = sky.content.copy(alpha = 0.8f),
                )
            }
            Spacer(Modifier.weight(1f))
            if (total > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onAllOn, Modifier.weight(1f).height(52.dp), enabled = !vm.busy,
                        colors = ButtonDefaults.buttonColors(containerColor = Glow.Lamp.fill, contentColor = Glow.Lamp.content),
                    ) {
                        GlyphIcon(Glyph.SUN, Glow.Lamp.content, Modifier.size(IconSize.Small))
                        Text("  Light it up")
                    }
                    Button(
                        onAllOff, Modifier.weight(1f).height(52.dp), enabled = !vm.busy,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xCC1B1730), contentColor = Color.White),
                    ) {
                        GlyphIcon(Glyph.MOON, Color.White, Modifier.size(IconSize.Small))
                        Text("  Lights out")
                    }
                }
            }
        }
    }
}

private val STARS = listOf(
    // Kept to the right and above the buttons, clear of the greeting.
    0.56f to 0.10f, 0.66f to 0.46f, 0.72f to 0.07f, 0.90f to 0.10f, 0.96f to 0.40f,
    0.80f to 0.56f, 0.58f to 0.32f, 0.86f to 0.30f,
)

private fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t.coerceIn(0f, 1f))

@Composable
private fun EmptyHome(onOpenSetup: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf(Glyph.BULB, Glyph.PLUG, Glyph.STRIP).forEach {
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) { GlyphIcon(it, MaterialTheme.colorScheme.primary, Modifier.size(IconSize.Large)) }
            }
        }
        Text("Let's light things up", style = MaterialTheme.typography.titleLarge)
        Text(
            "Connect your Hue Bridge, Tapo plugs and bulbs, and Govee lights. They'll show up here as tiles you can tap.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onOpenSetup) { Text("Connect devices") }
    }
}

/**
 * One device as a tile. Tap to switch, slide sideways to dim (the lit part of the tile
 * is the brightness), hold to rename. A lit tile glows; a sleeping one is quiet.
 */
@Composable
private fun DeviceTile(vm: HomeViewModel, d: Device, onEdit: () -> Unit) {
    val view = LocalView.current
    val state = vm.states[d.id]
    val on = state?.on ?: false
    val pending = vm.pending[d.id] == true
    val offline = state == null && vm.checked[d.id] == true
    // Plugs and on/off-only lights report no brightness. Govee reports it only if it answers.
    val dimmable = state?.brightness != null || (state == null && d.brand != Brand.TAPO)
    val glyph = d.glyph()
    val glow = if (glyph == Glyph.PLUG) Glow.Power else Glow.Lamp

    var level by remember(d.id) { mutableFloatStateOf((state?.brightness ?: 100) / 100f) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(state?.brightness) {
        if (!dragging) state?.brightness?.let { level = it / 100f }
    }
    var pressed by remember { mutableStateOf(false) }
    val currentOn by rememberUpdatedState(on)
    val currentOnEdit by rememberUpdatedState(onEdit)
    val currentDevice by rememberUpdatedState(d)

    val scale by animateFloatAsState(
        if (pressed || dragging) 0.96f else 1f,
        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow), label = "press",
    )
    val bg by animateColorAsState(
        if (on) glow.base else MaterialTheme.colorScheme.surfaceContainerHigh, tween(350), label = "bg",
    )
    val content by animateColorAsState(
        if (on) glow.content else MaterialTheme.colorScheme.onSurface, tween(350), label = "content",
    )
    val lit by animateFloatAsState(if (on) 1f else 0f, tween(450), label = "lit")
    val fillFraction by animateFloatAsState(
        if (dimmable) level else 1f, if (dragging) spring(stiffness = Spring.StiffnessHigh) else tween(300), label = "fill",
    )

    val status = when {
        offline -> "Not answering"
        state == null -> "Checking…"
        !on -> "Off"
        dimmable -> "On · ${(level * 100).roundToInt()}%"
        else -> "On"
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(150.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (offline) 0.6f else 1f
            }
            .clip(RoundedCornerShape(28.dp))
            .background(bg)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                contentDescription = d.name
                stateDescription = status
                onClick("Switch ${if (on) "off" else "on"}") { vm.toggle(d, !on); true }
                onLongClick("Brightness and settings") { currentOnEdit(); true }
            }
            .pointerInput(d.id) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    },
                    onTap = {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        vm.toggle(currentDevice, !currentOn)
                    },
                    onLongPress = {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        currentOnEdit()
                    },
                )
            }
            .then(
                if (!dimmable) Modifier
                else Modifier.pointerInput(d.id, dimmable) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onDragEnd = {
                            dragging = false
                            vm.setBrightness(currentDevice, (level * 100).roundToInt().coerceIn(1, 100))
                        },
                        onDragCancel = { dragging = false },
                    ) { change, dx ->
                        change.consume()
                        val next = (level + dx / size.width).coerceIn(0.01f, 1f)
                        // A soft tick every 10%, like the notches on a dimmer.
                        if ((next * 10).toInt() != (level * 10).toInt()) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        level = next
                    }
                },
            ),
    ) {
        // The lit part: as wide as the brightness, brighter than the rest of the tile.
        if (lit > 0f) {
            Box(
                Modifier.fillMaxHeight().fillMaxWidth(fillFraction.coerceIn(0.01f, 1f))
                    .graphicsLayer { alpha = lit }
                    .background(Brush.horizontalGradient(listOf(glow.halo, glow.fill))),
            )
        }
        Canvas(Modifier.matchParentSize()) {
            if (lit > 0f) {
                val c = Offset(38.dp.toPx(), 38.dp.toPx())
                val radius = 90.dp.toPx()
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f * lit), Color.Transparent), c, radius),
                    radius, c,
                )
            }
        }
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape)
                        .background(if (on) Color.White.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphIcon(
                        glyph,
                        if (on) glow.content else MaterialTheme.colorScheme.onSurfaceVariant,
                        Modifier.size(IconSize.Medium),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (pending) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = content)
                } else {
                    Box(
                        Modifier.size(12.dp).clip(CircleShape)
                            .background(if (on) glow.content else Color.Transparent)
                            .border(2.dp, if (on) glow.content else MaterialTheme.colorScheme.outline, CircleShape),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Text(
                d.name, style = MaterialTheme.typography.titleMedium, color = content,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Text(
                status,
                style = MaterialTheme.typography.labelMedium,
                color = if (offline) MaterialTheme.colorScheme.error else content.copy(alpha = 0.7f),
            )
        }
        AnimatedVisibility(
            dragging, Modifier.align(Alignment.Center),
            enter = fadeIn() + scaleIn(initialScale = 0.7f), exit = fadeOut() + scaleOut(targetScale = 0.7f),
        ) {
            Text(
                "${(level * 100).roundToInt()}%",
                style = MaterialTheme.typography.displaySmall,
                color = glow.content,
                modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.7f))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            )
        }
    }
}

/**
 * Everything about one device, opened by holding its tile: switch, a full-size brightness
 * slider (the button alternative to sliding on the tile), rename, and remove.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DeviceSheet(vm: HomeViewModel, d: Device, onDismiss: () -> Unit, onRemove: () -> Unit) {
    val view = LocalView.current
    val state = vm.states[d.id]
    val on = state?.on ?: false
    val offline = state == null && vm.checked[d.id] == true
    val dimmable = state?.brightness != null || (state == null && d.brand != Brand.TAPO)
    val glyph = d.glyph()
    val glow = if (glyph == Glyph.PLUG) Glow.Power else Glow.Lamp
    var name by remember(d.id) { mutableStateOf(d.name) }
    var level by remember(d.id) { mutableFloatStateOf((state?.brightness ?: 100).toFloat()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val badge by animateColorAsState(if (on) glow.fill else MaterialTheme.colorScheme.surfaceContainerHighest, label = "badge")
                Box(Modifier.size(56.dp).clip(CircleShape).background(badge), contentAlignment = Alignment.Center) {
                    GlyphIcon(glyph, if (on) glow.content else MaterialTheme.colorScheme.onSurfaceVariant, Modifier.size(IconSize.Large))
                }
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(d.name, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        listOf(d.brand.label, d.model, if (offline) "not answering" else "").filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (offline) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // One big switch: the whole row is the touch target.
            val rowBg by animateColorAsState(if (on) glow.base else MaterialTheme.colorScheme.surfaceContainerHigh, label = "switchRow")
            Row(
                Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(20.dp)).background(rowBg)
                    .toggleable(on, role = Role.Switch) {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        vm.toggle(d, it)
                    }
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (on) "On" else "Off", style = MaterialTheme.typography.titleLarge,
                    color = if (on) glow.content else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f),
                )
                Switch(checked = on, onCheckedChange = null)
            }

            if (dimmable) {
                Column {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text("Brightness", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("${level.roundToInt()}%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = level,
                        onValueChange = { level = it },
                        onValueChangeFinished = { vm.setBrightness(d, level.roundToInt()) },
                        valueRange = 1f..100f,
                    )
                    // Quick steps, for anyone who'd rather tap than drag.
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 40, 70, 100).forEach { pct ->
                            FilterChip(
                                selected = level.roundToInt() == pct,
                                onClick = { level = pct.toFloat(); vm.setBrightness(d, pct) },
                                label = { Text("$pct%") },
                                modifier = Modifier.height(48.dp),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                name, { name = it }, singleLine = true, label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = { vm.renameDevice(d, name.trim()); onDismiss() },
                enabled = name.isNotBlank() && name.trim() != d.name,
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Save name") }
            TextButton(onRemove, Modifier.align(Alignment.CenterHorizontally)) {
                Text("Remove from Home Control…", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}
