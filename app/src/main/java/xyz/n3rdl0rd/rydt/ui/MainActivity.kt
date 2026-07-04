package xyz.n3rdl0rd.rydt.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import xyz.n3rdl0rd.rydt.data.TokenStore
import xyz.n3rdl0rd.rydt.push.SyncWorker
import xyz.n3rdl0rd.rydt.push.TurnWatcherService
import xyz.n3rdl0rd.rydt.ui.games.GamesListScreen
import xyz.n3rdl0rd.rydt.ui.login.LoginScreen
import xyz.n3rdl0rd.rydt.ui.theme.RydtTheme

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* no-op: notifications simply won't show if denied */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            RydtTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RydtApp()
                }
            }
        }
    }
}

@Composable
private fun RydtApp() {
    val context = LocalContext.current
    val tokenStore = remember { TokenStore(context) }
    val token by tokenStore.tokenFlow.collectAsState()

    if (token.isNullOrBlank()) {
        LoginScreen(
            tokenStore = tokenStore,
            onLoggedIn = { ensureWatcherRunning(context) },
        )
    } else {
        LaunchedEffect(Unit) { ensureWatcherRunning(context) }

        Scaffold { padding ->
            Column(modifier = Modifier.padding(padding).fillMaxSize()) {
                BatteryOptimizationBanner()
                GamesListScreen(tokenStore = tokenStore)
            }
        }
    }
}

private fun ensureWatcherRunning(context: android.content.Context) {
    SyncWorker.enqueuePeriodic(context)
    ContextCompat.startForegroundService(context, Intent(context, TurnWatcherService::class.java))
}

@Composable
private fun BatteryOptimizationBanner() {
    val context = LocalContext.current
    val powerManager = remember { context.getSystemService(PowerManager::class.java) }
    val isIgnoringOptimizations = remember { powerManager.isIgnoringBatteryOptimizations(context.packageName) }

    if (!isIgnoringOptimizations) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("For reliable turn notifications, disable battery optimization for RYDT.")
            Button(
                onClick = {
                    val intent = Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${context.packageName}"),
                    )
                    context.startActivity(intent)
                },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text("Disable battery optimization")
            }
        }
    }
}
