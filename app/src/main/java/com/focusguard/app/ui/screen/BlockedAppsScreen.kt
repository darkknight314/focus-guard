package com.focusguard.app.ui.screen

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.data.db.entities.BlockedApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedAppsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as FocusGuardApp
    val coroutineScope = rememberCoroutineScope()

    // Reactive list from Room
    val blockedApps by produceState(initialValue = emptyList<BlockedApp>()) {
        app.blockedAppsRepository.getAllBlockedApps().collectLatest { value = it }
    }

    var showPicker by remember { mutableStateOf(false) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(false) }

    // App picker dialog
    if (showPicker) {
        AppPickerDialog(
            installedApps = installedApps,
            isLoading = isLoadingApps,
            alreadyBlocked = blockedApps.map { it.packageName }.toSet(),
            onAppSelected = { info ->
                coroutineScope.launch {
                    app.blockedAppsRepository.addBlockedApp(
                        BlockedApp(
                            packageName = info.packageName,
                            appName = info.appName
                        )
                    )
                }
            },
            onDismiss = { showPicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Blocked Apps") })
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    showPicker = true
                    if (installedApps.isEmpty() && !isLoadingApps) {
                        isLoadingApps = true
                        coroutineScope.launch {
                            installedApps = withContext(Dispatchers.IO) {
                                loadInstalledApps(context)
                            }
                            isLoadingApps = false
                        }
                    }
                }
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Block an app")
            }
        }
    ) { padding ->
        if (blockedApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No apps blocked yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap + to add apps to the block list",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }
                items(blockedApps, key = { it.packageName }) { blockedApp ->
                    BlockedAppCard(
                        blockedApp = blockedApp,
                        onDelete = {
                            coroutineScope.launch {
                                app.blockedAppsRepository.removeBlockedApp(blockedApp.packageName)
                            }
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

// ─────────────────────────── Blocked app card ────────────────────────────────

@Composable
private fun BlockedAppCard(blockedApp: BlockedApp, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = blockedApp.appName,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = blockedApp.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Remove from block list",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// ─────────────────────────── App picker dialog ───────────────────────────────

@Composable
private fun AppPickerDialog(
    installedApps: List<InstalledAppInfo>,
    isLoading: Boolean,
    alreadyBlocked: Set<String>,
    onAppSelected: (InstalledAppInfo) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Apps to Block") },
        text = {
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Loading installed apps…")
                    }
                }
            } else if (installedApps.isEmpty()) {
                Text("No user-installed apps found.")
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(installedApps, key = { it.packageName }) { info ->
                        val blocked = alreadyBlocked.contains(info.packageName)
                        AppPickerRow(
                            info = info,
                            isBlocked = blocked,
                            onToggle = {
                                if (!blocked) onAppSelected(info)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun AppPickerRow(
    info: InstalledAppInfo,
    isBlocked: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isBlocked) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = info.appName,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = info.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isBlocked) {
                Text(
                    text = "Blocked",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                TextButton(onClick = onToggle) {
                    Text("Block")
                }
            }
        }
    }
}

// ─────────────────────────── Package manager helper ──────────────────────────

private fun loadInstalledApps(context: Context): List<InstalledAppInfo> {
    val pm = context.packageManager
    val launchIntent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    return pm.queryIntentActivities(launchIntent, 0)
        .mapNotNull { ri ->
            val pkg = ri.activityInfo.packageName
            if (pkg == context.packageName) return@mapNotNull null  // skip self
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            InstalledAppInfo(packageName = pkg, appName = label)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.appName }
}
