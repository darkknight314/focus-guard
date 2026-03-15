package com.focusguard.app.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.data.db.entities.BlockedDomain
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockedSitesScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as FocusGuardApp
    val coroutineScope = rememberCoroutineScope()

    // Reactive list from Room — persists to DB so VPN service can read it
    val blockedDomains by produceState(initialValue = emptyList<BlockedDomain>()) {
        app.blockedDomainsRepository.getAllBlockedDomains().collectLatest { value = it }
    }

    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Blocked Sites") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Block a domain")
            }
        }
    ) { padding ->
        if (blockedDomains.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No sites blocked yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Tap + to add a domain to the block list",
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
                items(blockedDomains, key = { it.domain }) { blockedDomain ->
                    BlockedDomainCard(
                        blockedDomain = blockedDomain,
                        onDelete = {
                            coroutineScope.launch {
                                app.blockedDomainsRepository.removeBlockedDomain(blockedDomain.domain)
                            }
                        },
                        onToggleHardBlock = {
                            coroutineScope.launch {
                                app.blockedDomainsRepository.addBlockedDomain(
                                    blockedDomain.copy(hardBlock = !blockedDomain.hardBlock)
                                )
                            }
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddDomainDialog(
            onConfirm = { domain ->
                val cleaned = domain.first.trim().lowercase()
                    .removePrefix("https://").removePrefix("http://").removeSuffix("/")
                val hardBlock = domain.second
                if (cleaned.isNotEmpty() && blockedDomains.none { it.domain == cleaned }) {
                    coroutineScope.launch {
                        app.blockedDomainsRepository.addBlockedDomain(
                            BlockedDomain(domain = cleaned, hardBlock = hardBlock)
                        )
                    }
                }
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
private fun BlockedDomainCard(
    blockedDomain: BlockedDomain,
    onDelete: () -> Unit,
    onToggleHardBlock: () -> Unit
) {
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
                    text = blockedDomain.domain,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = if (blockedDomain.hardBlock) "🔒 Hard block" else "🧩 Puzzle mode",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (blockedDomain.hardBlock) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onToggleHardBlock) {
                Icon(
                    imageVector = if (blockedDomain.hardBlock) Icons.Filled.Lock else Icons.Filled.Extension,
                    contentDescription = "Toggle block mode",
                    tint = if (blockedDomain.hardBlock) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Remove domain",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun AddDomainDialog(onConfirm: (Pair<String, Boolean>) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    var hardBlock by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Block a Domain") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Domain (e.g. reddit.com)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (text.isNotBlank()) onConfirm(Pair(text, hardBlock)) }
                    )
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Switch(checked = hardBlock, onCheckedChange = { hardBlock = it })
                    Column {
                        Text(
                            text = if (hardBlock) "🔒 Hard block" else "🧩 Puzzle mode",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = if (hardBlock) "Completely blocked, no way through"
                                   else "Solve puzzles to access temporarily",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (text.isNotBlank()) onConfirm(Pair(text, hardBlock)) },
                enabled = text.isNotBlank()
            ) {
                Text("Block")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
