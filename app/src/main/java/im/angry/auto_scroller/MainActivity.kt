package im.angry.auto_scroller

import im.angry.auto_scroller.overlay.FloatingButtonController
import im.angry.auto_scroller.overlay.Command
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ServiceSetupScreen()
                }
            }
        }
    }
}

@Composable
fun ServiceSetupScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var isServiceEnabled by remember { mutableStateOf(checkServiceEnabled(context)) }
    var hasOverlay by remember { mutableStateOf(hasOverlayPermission(context)) }
    val preferencesRepository = (context.applicationContext as AutoScrollerApplication).preferencesRepository
    val scrollSpeed by preferencesRepository.scrollSpeed.collectAsState(initial = 20)
    val scrollSpeedText = remember(scrollSpeed) { scrollSpeed.toString() }
    val keepScreenOn by preferencesRepository.keepScreenOn.collectAsState(initial = true)
    val isFloatingButtonVisible by FloatingButtonController.isVisible.collectAsState(initial = false)
    val scope = rememberCoroutineScope()

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = object : androidx.lifecycle.LifecycleEventObserver {
            override fun onStateChanged(source: androidx.lifecycle.LifecycleOwner, event: androidx.lifecycle.Lifecycle.Event) {
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    isServiceEnabled = checkServiceEnabled(context)
                    hasOverlay = hasOverlayPermission(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "AutoScroller",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = if (isServiceEnabled) {
                        "Service is enabled"
                    } else {
                        "Enable the accessibility service to use the floating scroll button"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )

                if (isServiceEnabled) {
                    if (!hasOverlay) {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    context.startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            android.net.Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Grant Overlay Permission")
                        }
                    } else {
                        OutlinedTextField(
                            value = scrollSpeedText,
                            onValueChange = { newValue ->
                                val filtered = newValue.filter { it.isDigit() }
                                val num = filtered.toIntOrNull()
                                if (num == null || num in 1..100) {
                                    scope.launch {
                                        if (num != null) {
                                            preferencesRepository.setScrollSpeed(num)
                                        }
                                    }
                                }
                            },
                            label = { Text("Scroll speed (1-100)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Text("Keep screen on")
                            Switch(
                                checked = keepScreenOn,
                                onCheckedChange = { enabled ->
                                    scope.launch {
                                        preferencesRepository.setKeepScreenOn(enabled)
                                    }
                                }
                            )
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    FloatingButtonController.send(Command.Toggle)
                                }
                            }
                        ) {
                            Text(if (isFloatingButtonVisible) "Hide Floating Button" else "Show Floating Button")
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        },
                        enabled = !isServiceEnabled
                    ) {
                        Text("Enable Service")
                    }
                }
            }
        }
        if (isServiceEnabled && hasOverlay) {
            androidx.compose.material3.Text(
                text = "Long-press drag to move • Swipe up/down to adjust speed • Tap to start/stop",
                style = MaterialTheme.typography.bodySmall,
                color = androidx.compose.ui.graphics.Color.Gray,
                modifier = Modifier
                    .padding(top = 24.dp)
                    .padding(horizontal = 16.dp)
            )
        }
    }
}

private fun checkServiceEnabled(context: Context): Boolean {
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val expectedComponent = "${context.packageName}/${im.angry.auto_scroller.service.AutoScrollAccessibilityService::class.java.name}"
    return enabledServices.contains(expectedComponent)
}

private fun hasOverlayPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Settings.canDrawOverlays(context)
    } else {
        true
    }
}
