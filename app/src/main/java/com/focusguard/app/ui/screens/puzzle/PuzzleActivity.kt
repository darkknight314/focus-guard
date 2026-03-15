package com.focusguard.app.ui.screens.puzzle

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.data.datastore.Settings
import com.focusguard.app.domain.model.Puzzle
import com.focusguard.app.domain.puzzle.PuzzleManager
import com.focusguard.app.domain.puzzle.PuzzleType
import com.focusguard.app.service.AppMonitorService
import com.focusguard.app.service.FocusVpnService
import com.focusguard.app.ui.theme.FocusGuardTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class PuzzleActivity : ComponentActivity() {

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "blocked_package"
        const val EXTRA_BLOCKED_DOMAIN = "blocked_domain"
        const val EXTRA_COOLDOWN_MINUTES = "cooldown_minutes"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Display over the lock screen and keep the screen on
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        // Block system Back — user must solve puzzles to leave
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit  // intentionally do nothing
        })

        val blockedPackage = intent.getStringExtra(EXTRA_BLOCKED_PACKAGE) ?: ""
        val blockedDomain = intent.getStringExtra(EXTRA_BLOCKED_DOMAIN) ?: ""
        val cooldownMinutes = intent.getIntExtra(EXTRA_COOLDOWN_MINUTES, 0)
        val app = applicationContext as FocusGuardApp
        val settings = runBlocking { app.settingsRepository.settings.first() }
        val puzzleManager = PuzzleManager()

        // Determine if this is an app block or domain block
        val isAppBlock = blockedPackage.isNotEmpty()
        val blockLabel = if (isAppBlock) "App Blocked" else "Site Blocked"
        val blockSubtitle = if (isAppBlock) blockedPackage else blockedDomain

        setContent {
            FocusGuardTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PuzzleScreen(
                        settings = settings,
                        puzzleManager = puzzleManager,
                        blockLabel = blockLabel,
                        blockSubtitle = blockSubtitle,
                        cooldownMinutes = if (isAppBlock) cooldownMinutes else 10,
                        onAllSolved = {
                            if (isAppBlock) {
                                grantAppCooldown(blockedPackage, cooldownMinutes)
                            } else {
                                grantDomainAccess(blockedDomain)
                            }
                            finish()
                        }
                    )
                }
            }
        }
    }

    private fun grantAppCooldown(blockedPackage: String, cooldownMinutes: Int) {
        AppMonitorService.cooldownMap[blockedPackage] =
            System.currentTimeMillis() + cooldownMinutes * 60_000L

        val intent = Intent(this, AppMonitorService::class.java).apply {
            action = AppMonitorService.ACTION_GRANT_COOLDOWN
            putExtra(AppMonitorService.EXTRA_PACKAGE_NAME, blockedPackage)
            putExtra(AppMonitorService.EXTRA_COOLDOWN_MINUTES, cooldownMinutes)
        }
        startService(intent)
    }

    private fun grantDomainAccess(domain: String) {
        // Unlock in-memory immediately
        val baseDomain = getBaseDomain(domain)
        FocusVpnService.unlockedDomains[baseDomain] =
            System.currentTimeMillis() + 10 * 60_000L

        // Also notify the service
        val intent = Intent(this, FocusVpnService::class.java).apply {
            action = FocusVpnService.ACTION_GRANT_DOMAIN_ACCESS
            putExtra(FocusVpnService.EXTRA_DOMAIN, domain)
        }
        startService(intent)
    }

    private fun getBaseDomain(domain: String): String {
        val parts = domain.split('.')
        return if (parts.size >= 2) parts.takeLast(2).joinToString(".") else domain
    }
}

// ─────────────────────────── Puzzle screen ───────────────────────────────────

@Composable
private fun PuzzleScreen(
    settings: Settings,
    puzzleManager: PuzzleManager,
    blockLabel: String,
    blockSubtitle: String,
    cooldownMinutes: Int,
    onAllSolved: () -> Unit
) {
    val puzzleType = runCatching { PuzzleType.valueOf(settings.puzzleType) }
        .getOrDefault(PuzzleType.MATH)
    val difficulty = settings.puzzleDifficulty
    val totalPuzzles = settings.puzzleCount

    var currentIndex by remember { mutableStateOf(0) }
    var currentPuzzle by remember {
        mutableStateOf(puzzleManager.generatePuzzle(puzzleType, difficulty))
    }
    var showSuccess by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // ── Header ──
        Text(
            text = blockLabel,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = blockSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Solve ${totalPuzzles} puzzle${if (totalPuzzles != 1) "s" else ""} to unlock" +
                    if (cooldownMinutes > 0) " for $cooldownMinutes min" else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ── Progress bar ──
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Puzzle ${currentIndex + 1} of $totalPuzzles",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(currentIndex * 100f / totalPuzzles).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { currentIndex.toFloat() / totalPuzzles.toFloat() },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Puzzle card ──
        AnimatedContent(
            targetState = currentPuzzle,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "puzzle_transition"
        ) { puzzle ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    puzzleManager.PuzzleUI(
                        puzzle = puzzle,
                        onSolved = {
                            showSuccess = true
                            val nextIndex = currentIndex + 1
                            if (nextIndex >= totalPuzzles) {
                                onAllSolved()
                            } else {
                                currentIndex = nextIndex
                                currentPuzzle = puzzleManager.generatePuzzle(puzzleType, difficulty)
                                showSuccess = false
                            }
                        }
                    )
                }
            }
        }

        if (showSuccess && currentIndex < totalPuzzles) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = "✓  Correct! Next puzzle...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Text(
            text = "You must complete all puzzles to continue.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 24.dp)
        )
    }
}
