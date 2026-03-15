package com.focusguard.app

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.focusguard.app.service.AppMonitorService
import com.focusguard.app.service.FocusVpnService
import com.focusguard.app.ui.navigation.FocusGuardNavHost
import com.focusguard.app.ui.theme.FocusGuardTheme

class MainActivity : ComponentActivity() {

    // VPN consent launcher
    private val vpnConsentLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            startVpnService()
        }
        // Re-compose will pick up the new state via onResume
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FocusGuardTheme {
                MainScreen(
                    onRequestVpn = { prepareAndStartVpn() }
                )
            }
        }
    }

    private fun prepareAndStartVpn() {
        val intent = VpnService.prepare(this)
        if (intent != null) {
            // User needs to consent — show system dialog
            vpnConsentLauncher.launch(intent)
        } else {
            // Already consented
            startVpnService()
        }
    }

    private fun startVpnService() {
        val intent = Intent(this, FocusVpnService::class.java).apply {
            action = FocusVpnService.ACTION_START
        }
        startService(intent)
    }
}

@Composable
private fun MainScreen(onRequestVpn: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasUsageAccess by remember { mutableStateOf(checkUsageStatsPermission(context)) }
    var hasOverlayPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }

    // Re-check permissions when resuming (user may have just granted them in Settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = checkUsageStatsPermission(context)
                hasOverlayPermission = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Start services once both permissions are granted
    LaunchedEffect(hasUsageAccess, hasOverlayPermission) {
        if (hasUsageAccess && hasOverlayPermission) {
            // Start app monitor service
            val intent = Intent(context, AppMonitorService::class.java)
            context.startForegroundService(intent)
            // Start VPN for domain blocking
            onRequestVpn()
        }
    }

    if (!hasUsageAccess || !hasOverlayPermission) {
        PermissionSetupScreen(
            hasUsageAccess = hasUsageAccess,
            hasOverlayPermission = hasOverlayPermission,
            onRequestUsageAccess = {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            },
            onRequestOverlayPermission = {
                context.startActivity(
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                        .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                )
            }
        )
    } else {
        FocusGuardNavHost()
    }
}

@Composable
private fun PermissionSetupScreen(
    hasUsageAccess: Boolean,
    hasOverlayPermission: Boolean,
    onRequestUsageAccess: () -> Unit,
    onRequestOverlayPermission: () -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Setup Required",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "FocusGuard needs special permissions to block apps and websites.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(32.dp))

            // Usage Access
            PermissionCard(
                title = "Usage Access",
                description = "Lets FocusGuard detect which app is in the foreground",
                granted = hasUsageAccess,
                onRequest = onRequestUsageAccess
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Overlay Permission
            PermissionCard(
                title = "Display Over Other Apps",
                description = "Find FocusGuard in the list and enable the toggle",
                granted = hasOverlayPermission,
                onRequest = onRequestOverlayPermission
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "After granting both permissions, this screen will disappear automatically.\nA VPN consent dialog will appear for website blocking.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (granted) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!granted) {
                Button(onClick = onRequest) {
                    Text("Grant")
                }
            }
        }
    }
}

private fun checkUsageStatsPermission(context: Context): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
    val mode = appOps.unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS,
        Process.myUid(),
        context.packageName
    )
    return mode == AppOpsManager.MODE_ALLOWED
}
