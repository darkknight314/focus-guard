package com.focusguard.app.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.domain.model.Difficulty
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as FocusGuardApp
    val coroutineScope = rememberCoroutineScope()

    // Local UI state, initialised from DataStore and written back on every change
    var blockerEnabled by remember { mutableStateOf(true) }
    var selectedDifficulty by remember { mutableStateOf(Difficulty.MEDIUM) }
    var puzzleType by remember { mutableStateOf("MATH") }
    var puzzleCount by remember { mutableStateOf(3) }
    var cooldownMinutes by remember { mutableStateOf(0) }

    // Load persisted settings and keep in sync while the screen is visible
    LaunchedEffect(Unit) {
        app.settingsRepository.settings.collect { s ->
            blockerEnabled = s.blockerEnabled
            selectedDifficulty = s.puzzleDifficulty
            puzzleType = s.puzzleType
            puzzleCount = s.puzzleCount
            cooldownMinutes = s.cooldownMinutes
        }
    }

    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Settings") })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Blocker toggle
            SettingsSection(title = "General") {
                SettingsToggleRow(
                    title = "Enable Blocker",
                    subtitle = "Intercept blocked apps and prompt for puzzles",
                    checked = blockerEnabled,
                    onCheckedChange = {
                        blockerEnabled = it
                        coroutineScope.launch { app.settingsRepository.setBlockerEnabled(it) }
                    }
                )
            }

            // Puzzle settings
            SettingsSection(title = "Puzzle") {
                // Difficulty
                Column {
                    Text(
                        text = "Difficulty",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Difficulty.entries.forEach { diff ->
                            FilterChip(
                                selected = selectedDifficulty == diff,
                                onClick = {
                                    selectedDifficulty = diff
                                    coroutineScope.launch {
                                        app.settingsRepository.setPuzzleDifficulty(diff)
                                    }
                                },
                                label = { Text(diff.name.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // Puzzle type
                Column {
                    Text(
                        text = "Puzzle Type",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("MATH", "CHESS", "RANDOM").forEach { type ->
                            FilterChip(
                                selected = puzzleType == type,
                                onClick = {
                                    puzzleType = type
                                    coroutineScope.launch {
                                        app.settingsRepository.setPuzzleType(type)
                                    }
                                },
                                label = { Text(type.lowercase().replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                // Puzzle count (1-5)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Puzzles to Solve",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$puzzleCount",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = puzzleCount.toFloat(),
                        onValueChange = { puzzleCount = it.toInt() },
                        onValueChangeFinished = {
                            coroutineScope.launch { app.settingsRepository.setPuzzleCount(puzzleCount) }
                        },
                        valueRange = 1f..5f,
                        steps = 3
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("1", style = MaterialTheme.typography.labelSmall)
                        Text("5", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Cooldown settings
            SettingsSection(title = "Access Control") {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cooldown After Access",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (cooldownMinutes == 0) "Off" else "$cooldownMinutes min",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = cooldownMinutes.toFloat(),
                        onValueChange = { cooldownMinutes = it.toInt() },
                        onValueChangeFinished = {
                            coroutineScope.launch {
                                app.settingsRepository.setCooldownMinutes(cooldownMinutes)
                            }
                        },
                        valueRange = 0f..120f,
                        steps = 23
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Off", style = MaterialTheme.typography.labelSmall)
                        Text("2 hrs", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
