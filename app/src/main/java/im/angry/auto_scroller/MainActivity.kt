package im.angry.auto_scroller

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import im.angry.auto_scroller.service.AutoScrollAccessibilityService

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
    var service by remember { mutableStateOf<AutoScrollAccessibilityService?>(null) }
    var isServiceEnabled by remember { mutableStateOf(checkServiceEnabled(context)) }
    var floatingButtonVisible by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                if (binder is AutoScrollAccessibilityService.LocalBinder) {
                    android.util.Log.i("aaa", "bound!")
                    service = binder.getService()
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
            }
        }

        context.bindService(
            Intent(context, AutoScrollAccessibilityService::class.java),
            connection,
            Context.BIND_AUTO_CREATE
        )

        onDispose {
            context.unbindService(connection)
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = object : androidx.lifecycle.LifecycleEventObserver {
            override fun onStateChanged(source: androidx.lifecycle.LifecycleOwner, event: androidx.lifecycle.Lifecycle.Event) {
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    isServiceEnabled = checkServiceEnabled(context)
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
                    if (!hasOverlayPermission(context)) {
                        Button(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        android.net.Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        }) {
                            Text("Grant Overlay Permission")
                        }
                    } else {
                        Button(
                            onClick = {
                                floatingButtonVisible = !floatingButtonVisible
                                if (floatingButtonVisible) {
                                    service!!.showFloatingButton()
                                } else {
                                    service!!.hideFloatingButton()
                                }
                            }
                        ) {
                            Text(if (floatingButtonVisible) "Hide Floating Button" else "Show Floating Button")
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
    }
}

private fun checkServiceEnabled(context: Context): Boolean {
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    val expectedComponent = "${context.packageName}/${AutoScrollAccessibilityService::class.java.name}"
    return enabledServices.contains(expectedComponent)
}

private fun hasOverlayPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        Settings.canDrawOverlays(context)
    } else {
        true
    }
}
