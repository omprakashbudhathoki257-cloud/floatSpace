package com.floatspace.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

private enum class Screen(val label: String) { HOME("Home"), APPS("Apps"), FAVORITES("Favorites"), SETTINGS("Settings") }

class MainActivity : ComponentActivity() {
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { FloatSpaceApp() }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun FloatSpaceApp() {
        val context = LocalContext.current
        val repository = remember { SettingsRepository(context.applicationContext) }
        val appRepository = remember { AppRepository(context.applicationContext) }
        val settings by repository.settings.collectAsStateWithLifecycle(initialValue = UserSettings())
        val scope = rememberCoroutineScope()
        var apps by remember { mutableStateOf<List<LaunchableApp>>(emptyList()) }
        var screen by remember { mutableStateOf(Screen.HOME) }
        var query by remember { mutableStateOf("") }
        var statusMessage by remember { mutableStateOf<String?>(null) }
        var compatibility by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) { apps = appRepository.launchableApps() }

        val launch: (LaunchableApp) -> Unit = { app ->
            val outcome = FloatingWindowLauncher(context).launch(app.packageName)
            statusMessage = outcome.message
            if (outcome.result == LaunchResult.STARTED) scope.launch { repository.recordRecent(app.packageName) }
        }

        MaterialTheme(colorScheme = if (settings.darkTheme) darkColorScheme() else lightColorScheme()) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text(if (compatibility) "Compatibility" else "FloatSpace", fontWeight = FontWeight.Bold) },
                        navigationIcon = if (compatibility) ({ IconButton(onClick = { compatibility = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } }) else ({}),
                        actions = { if (!compatibility) IconButton(onClick = { compatibility = true }) { Icon(Icons.Default.Info, "Compatibility information") } }
                    )
                },
                bottomBar = { if (!compatibility) NavigationBar { Screen.entries.forEach { item -> NavigationBarItem(selected = screen == item, onClick = { screen = item }, icon = { Icon(item.icon(), item.label) }, label = { Text(item.label) }) } } }
            ) { padding ->
                if (compatibility) {
                    CompatibilityScreen(Modifier.padding(padding))
                } else {
                    Column(Modifier.fillMaxSize().padding(padding)) {
                        statusMessage?.let { message ->
                            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Info, null); Spacer(Modifier.width(8.dp)); Text(message, style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                        when (screen) {
                            Screen.HOME -> HomeScreen(settings, apps, repository, launch, { screen = Screen.APPS }, { compatibility = true }, { statusMessage = it })
                            Screen.APPS -> AppListScreen("All applications", apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) }, query, { query = it }, settings, repository, launch)
                            Screen.FAVORITES -> AppListScreen("Favorites", apps.filter { it.packageName in settings.favorites }, query, { query = it }, settings, repository, launch)
                            Screen.SETTINGS -> SettingsScreen(settings, repository, { statusMessage = it })
                        }
                    }
                }
            }
        }
    }
}

private fun Screen.icon() = when (this) {
    Screen.HOME -> Icons.Default.Bolt
    Screen.APPS -> Icons.Default.Apps
    Screen.FAVORITES -> Icons.Default.Favorite
    Screen.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun HomeScreen(settings: UserSettings, apps: List<LaunchableApp>, repository: SettingsRepository, launch: (LaunchableApp) -> Unit, openApps: () -> Unit, openCompatibility: () -> Unit, report: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val overlayAllowed = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(context)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(20.dp)) {
                    Text("Your apps, within reach.", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp)); Text("Launch supported apps using Android's native floating-window request.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, null); Spacer(Modifier.width(8.dp)); Text(if (settings.bubbleEnabled) "Floating bubble is on" else "Floating bubble is off", modifier = Modifier.weight(1f))
                        Switch(checked = settings.bubbleEnabled, onCheckedChange = { enabled ->
                            if (enabled && !overlayAllowed) {
                                report("Allow FloatSpace to appear on top of other apps, then turn the bubble on again.")
                                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                            } else { scope.launch { repository.setBubbleEnabled(enabled) }; if (enabled) ContextCompat.startForegroundService(context, Intent(context, BubbleService::class.java)) else context.stopService(Intent(context, BubbleService::class.java)) }
                        })
                    }
                    if (!overlayAllowed) { Spacer(Modifier.height(8.dp)); Text("Overlay permission is required for the bubble.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        item { SectionTitle("Recently used", "${settings.recents.size} apps") }
        val recentApps = settings.recents.mapNotNull { packageName -> apps.firstOrNull { it.packageName == packageName } }
        if (recentApps.isEmpty()) item { EmptyState("Apps you launch will appear here.") }
        items(recentApps, key = { it.packageName }) { app -> AppRow(app, app.packageName in settings.favorites, { launch(app) }, { scope.launch { repository.toggleFavorite(app.packageName) } }) }
        item { SectionTitle("Quick start", "") }
        item { OutlinedButton(onClick = openApps, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Apps, null); Spacer(Modifier.width(8.dp)); Text("Choose an application") } }
        item { Text("Floating windows depend on Android and ColorOS policy. See compatibility notes for details.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable { openCompatibility() }) }
    }
}

@Composable
private fun AppListScreen(title: String, apps: List<LaunchableApp>, query: String, setQuery: (String) -> Unit, settings: UserSettings, repository: SettingsRepository, launch: (LaunchableApp) -> Unit) {
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(value = query, onValueChange = setQuery, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), singleLine = true, leadingIcon = { Icon(Icons.Default.Search, null) }, placeholder = { Text("Search installed apps") })
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
        if (apps.isEmpty()) EmptyState(if (title == "Favorites") "Star an app to keep it here." else "No matching launchable apps found.") else LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) { items(apps, key = { it.packageName }) { app -> AppRow(app, app.packageName in settings.favorites, { launch(app) }, { scope.launch { repository.toggleFavorite(app.packageName) } }) } }
    }
}

@Composable
private fun AppRow(app: LaunchableApp, favorite: Boolean, launch: () -> Unit, toggleFavorite: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth().clickable(onClick = launch)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AppIcon(app, Modifier.size(44.dp)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(app.label, fontWeight = FontWeight.Medium); Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1) }
            IconButton(onClick = toggleFavorite) { Icon(if (favorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder, "Favorite", tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
            IconButton(onClick = launch) { Icon(Icons.Default.Launch, "Launch") }
        }
    }
}

@Composable
private fun AppIcon(app: LaunchableApp, modifier: Modifier = Modifier) { AndroidView(factory = { android.widget.ImageView(it).apply { scaleType = android.widget.ImageView.ScaleType.CENTER_CROP; setImageDrawable(app.applicationInfo.loadIcon(it.packageManager)) } }, modifier = modifier.clip(RoundedCornerShape(12.dp))) }

@Composable private fun SectionTitle(title: String, trailing: String) { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f)); Text(trailing, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) } }
@Composable private fun EmptyState(text: String) { Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant) } }

@Composable
private fun SettingsScreen(settings: UserSettings, repository: SettingsRepository, report: (String) -> Unit) {
    val context = LocalContext.current; val scope = rememberCoroutineScope(); val overlayAllowed = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(context)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SettingSwitch("Floating bubble", "Keep the FloatSpace shortcut above other apps", settings.bubbleEnabled, { enabled -> if (enabled && !overlayAllowed) { report("Overlay access is required. Opening Android settings."); context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))) } else { scope.launch { repository.setBubbleEnabled(enabled) }; if (enabled) ContextCompat.startForegroundService(context, Intent(context, BubbleService::class.java)) else context.stopService(Intent(context, BubbleService::class.java)) } }) }
        item { SettingSwitch("Dark theme", "Use a darker interface", settings.darkTheme, { scope.launch { repository.setDarkTheme(it) } }, if (settings.darkTheme) Icons.Default.DarkMode else Icons.Default.LightMode) }
        item { Card { Column(Modifier.padding(16.dp)) { Text("Bubble size", fontWeight = FontWeight.Medium); Text("${settings.bubbleSize} dp", style = MaterialTheme.typography.bodySmall); Slider(value = settings.bubbleSize.toFloat(), onValueChange = { scope.launch { repository.setBubbleSize(it.toInt()) } }, valueRange = 44f..76f, steps = 7) } } }
        item { Card { Column(Modifier.padding(16.dp)) { Text("Bubble opacity", fontWeight = FontWeight.Medium); Text("${(settings.bubbleOpacity * 100).toInt()}%", style = MaterialTheme.typography.bodySmall); Slider(value = settings.bubbleOpacity, onValueChange = { scope.launch { repository.setBubbleOpacity(it) } }, valueRange = .45f..1f) } } }
        item { HorizontalDivider() }
        item { Text("Permissions & device", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
        item { PermissionCard("Appear on top", overlayAllowed, "Required for the floating bubble", { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))) }) }
        item { PermissionCard("Native floating support", true, "Android 14 / ColorOS 14 can choose to honor launch bounds; each app may behave differently.", null) }
        item { Text("Startup behavior", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp)) }
        item { Text("FloatSpace starts only after you enable the bubble. Android may stop background services under battery restrictions; allow background activity for FloatSpace if your device prompts you.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit, icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Default.Tune) { Card { Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Medium); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }; Switch(checked, onChange) } } }
@Composable private fun PermissionCard(title: String, granted: Boolean, subtitle: String, action: (() -> Unit)?) { Card { Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) { Icon(if (granted) Icons.Default.CheckCircle else Icons.Default.Info, null, tint = if (granted) Color(0xFF4CAF50) else MaterialTheme.colorScheme.error); Spacer(Modifier.width(12.dp)); Column(Modifier.weight(1f)) { Text(title, fontWeight = FontWeight.Medium); Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }; if (!granted && action != null) OutlinedButton(action) { Text("Allow") } } } }

@Composable
private fun CompatibilityScreen(modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) { Column(Modifier.padding(18.dp)) { Text("What FloatSpace can verify", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold); Spacer(Modifier.height(8.dp)); Text("FloatSpace sends a supported Android launch request with sensible bounds. It does not claim success just because the app started.") } } }
        item { InfoBlock("Native window ownership", "The Android system and ColorOS own external app windows. Moving, resizing, minimizing, and closing are available only when the system exposes them.") }
        item { InfoBlock("Per-app behavior", "Instagram, YouTube, and other apps may open floating, split-screen, or fullscreen depending on their manifest, current device policy, and ColorOS rules. Test each app on your phone.") }
        item { InfoBlock("No hidden controls", "FloatSpace uses public Android APIs only. It does not use root, private OPPO APIs, screen mirroring, or simulated app interfaces.") }
        item { Text("Recommended test", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold); Text("Enable the bubble, launch an app from All applications, and observe whether ColorOS presents a floating window. If it opens fullscreen, FloatSpace cannot force that app into a window without unsupported or privileged APIs.", style = MaterialTheme.typography.bodyMedium) }
    }
}
@Composable private fun InfoBlock(title: String, body: String) { Card { Column(Modifier.padding(16.dp)) { Text(title, fontWeight = FontWeight.SemiBold); Spacer(Modifier.height(4.dp)); Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) } } }
