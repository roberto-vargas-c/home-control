package app.homecontrol.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import app.homecontrol.automation.Scheduler
import app.homecontrol.data.Brand

@Composable
fun SetupScreen(vm: HomeViewModel, modifier: Modifier) {
    val context = LocalContext.current
    val s = vm.settings
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 20.dp, 16.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val count = { b: Brand -> vm.devices.count { it.brand == b } }
        fun linked(n: Int) = if (n == 1) "1 device" else "$n devices"
        ScreenTitle("Setup", "Connect your lights and keep schedules on time.")
        if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())

        // ---- Reliability ----
        if (!Scheduler.canScheduleExact(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Section("Allow on-time automations", Glyph.SUN, Color(0xFFFFB648), "Needed", ok = false) {
                Text("Android needs the \"Alarms & reminders\" permission so your morning lights fire on the minute.")
                Button({
                    context.startActivity(
                        Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                    )
                }) { Text("Allow") }
            }
        }
        Section("Battery", Glyph.PLUG, Color(0xFF34D399), null) {
            Text("For reliable schedules, set Home Control's battery usage to \"Unrestricted\".")
            OutlinedButton({
                context.startActivity(
                    Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                )
            }) { Text("Open app settings") }
        }

        // ---- Hue ----
        Section(
            "Philips Hue", Glyph.BULB, Color(0xFFFFB648),
            if (s.hueUsername.isEmpty()) "Not paired" else "Paired · ${linked(count(Brand.HUE))}",
            ok = s.hueUsername.isNotEmpty(),
        ) {
            var ip by remember(s.hueBridgeIp) { mutableStateOf(s.hueBridgeIp) }
            OutlinedTextField(
                ip, { ip = it; vm.saveSettings(vm.settings.copy(hueBridgeIp = it.trim())) },
                label = { Text("Bridge IP") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({ vm.findHueBridge() }) { Text("Find bridge") }
                Button({ vm.pairHue() }) { Text("Pair") }
            }
            Text(
                if (s.hueUsername.isEmpty()) "Press the round button on the bridge, then tap Pair within 30 seconds."
                else "Paired ✓",
                style = MaterialTheme.typography.bodySmall,
            )
            if (s.hueUsername.isNotEmpty()) OutlinedButton({ vm.importHueLights() }) { Text("Re-import lights") }
        }

        // ---- Tapo ----
        Section(
            "Tapo", Glyph.PLUG, Color(0xFF34D399),
            if (count(Brand.TAPO) == 0) "No devices yet" else linked(count(Brand.TAPO)),
            ok = count(Brand.TAPO) > 0,
        ) {
            var email by remember(s.tapoEmail) { mutableStateOf(s.tapoEmail) }
            var password by remember(s.tapoPassword) { mutableStateOf(s.tapoPassword) }
            var ip by remember { mutableStateOf("") }
            var name by remember { mutableStateOf("") }
            Text(
                "Uses your Tapo account login, checked by the device itself on your Wi-Fi. " +
                    "In the Tapo app, turn on Me > Third-Party Services > Third-Party Compatibility.",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedTextField(email, { email = it }, label = { Text("Tapo email") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
            OutlinedTextField(password, { password = it }, label = { Text("Tapo password") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
            Button(
                { vm.saveSettings(vm.settings.copy(tapoEmail = email.trim(), tapoPassword = password)); vm.message = "Tapo login saved" },
                enabled = email.isNotBlank() && password.isNotBlank(),
            ) { Text("Save login") }
            Text("Add a device: find its IP in the Tapo app > device > settings > Device info.", style = MaterialTheme.typography.bodySmall)
            OutlinedTextField(ip, { ip = it }, label = { Text("Device IP") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
            OutlinedTextField(name, { name = it }, label = { Text("Name (optional)") }, singleLine = true)
            Button({ vm.addTapo(ip, name); ip = ""; name = "" }, enabled = ip.isNotBlank()) { Text("Add Tapo device") }
        }

        // ---- Govee ----
        Section(
            "Govee", Glyph.STRIP, Color(0xFFB7A6FF),
            if (count(Brand.GOVEE) == 0) "No devices yet" else linked(count(Brand.GOVEE)),
            ok = count(Brand.GOVEE) > 0,
        ) {
            Text(
                "In the Govee Home app, open each device > settings and switch on \"LAN Control\". Then scan.",
                style = MaterialTheme.typography.bodySmall,
            )
            Button({ vm.scanGovee() }, enabled = !vm.busy) { Text("Scan for Govee devices") }
            Text(
                "Scan again if a device got a new IP: it keeps its name and automations.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        // ---- Shortcuts ----
        Section("Quick Settings tile", Glyph.MOON, Color(0xFF7B6CF6), null) {
            Text(
                "Swipe down twice from the top of the screen, tap the pencil, and drag \"All lights off\" " +
                    "into your tiles to switch everything off without opening the app.",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** A setup card: a coloured badge, the title, and a little status pill on the right. */
@Composable
private fun Section(
    title: String,
    glyph: Glyph,
    accent: Color,
    status: String?,
    ok: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) { GlyphIcon(glyph, accent, Modifier.size(24.dp)) }
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(start = 12.dp))
            if (status != null) {
                Text(
                    if (ok) "✓ $status" else status,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (ok) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(50))
                        .background(if (ok) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHighest)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
        content()
    }
}
