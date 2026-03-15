package com.focusguard.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.focusguard.app.FocusGuardApp
import com.focusguard.app.ui.screens.puzzle.PuzzleActivity
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class AppMonitorService : Service() {

    companion object {
        private const val CHANNEL_ID = "focus_guard_monitor"
        private const val NOTIFICATION_ID = 1

        const val ACTION_GRANT_COOLDOWN = "com.focusguard.app.GRANT_COOLDOWN"
        const val EXTRA_PACKAGE_NAME = "package_name"
        const val EXTRA_COOLDOWN_MINUTES = "cooldown_minutes"

        // packageName -> System.currentTimeMillis() expiry of the cooldown window
        val cooldownMap = mutableMapOf<String, Long>()

        // Apps that solved puzzles and are still in foreground (cooldown=0 case)
        val passedApps = mutableSetOf<String>()
    }

    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    // Track the last app for which we launched PuzzleActivity so we don't spam it
    private var lastLaunchedForApp: String? = null
    private var previousForegroundPkg: String? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        startMonitoring()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_GRANT_COOLDOWN -> {
                val pkg = intent.getStringExtra(EXTRA_PACKAGE_NAME) ?: return START_STICKY
                val minutes = intent.getIntExtra(EXTRA_COOLDOWN_MINUTES, 0)
                if (minutes > 0) {
                    cooldownMap[pkg] = System.currentTimeMillis() + minutes * 60_000L
                } else {
                    cooldownMap.remove(pkg)
                    // No cooldown: mark as passed so we don't re-launch while it stays foreground
                    passedApps.add(pkg)
                }
                // Reset so we can detect the next violation after cooldown expires
                if (lastLaunchedForApp == pkg) lastLaunchedForApp = null
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    private fun startMonitoring() {
        serviceScope.launch {
            val app = applicationContext as FocusGuardApp
            while (isActive) {
                try {
                    val settings = app.settingsRepository.settings.first()
                    if (!settings.blockerEnabled) {
                        delay(2_000)
                        continue
                    }

                    val foregroundPkg = getForegroundApp()

                    // Clear passed state when app leaves the foreground
                    if (previousForegroundPkg != null && previousForegroundPkg != foregroundPkg) {
                        passedApps.remove(previousForegroundPkg)
                    }
                    previousForegroundPkg = foregroundPkg

                    if (foregroundPkg != null && foregroundPkg != packageName) {
                        val isBlocked = app.blockedAppsRepository.isAppBlocked(foregroundPkg)
                        if (isBlocked) {
                            val cooldownExpiry = cooldownMap[foregroundPkg] ?: 0L
                            val inCooldown = settings.cooldownMinutes > 0 && System.currentTimeMillis() < cooldownExpiry
                            if (!inCooldown && !passedApps.contains(foregroundPkg) && lastLaunchedForApp != foregroundPkg) {
                                lastLaunchedForApp = foregroundPkg
                                launchPuzzleActivity(foregroundPkg, settings.cooldownMinutes)
                            }
                        } else {
                            // App is no longer blocked (was removed from list) — clear guard
                            if (lastLaunchedForApp == foregroundPkg) lastLaunchedForApp = null
                        }
                    }
                } catch (_: Exception) {
                    // Keep monitoring even if one iteration errors
                }
                delay(1_000)
            }
        }
    }

    private fun getForegroundApp(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 10_000, now)
        return stats
            ?.filter { it.lastTimeUsed > 0 }
            ?.maxByOrNull { it.lastTimeUsed }
            ?.packageName
    }

    private fun launchPuzzleActivity(blockedPackage: String, cooldownMinutes: Int) {
        val intent = Intent(this, PuzzleActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(PuzzleActivity.EXTRA_BLOCKED_PACKAGE, blockedPackage)
            putExtra(PuzzleActivity.EXTRA_COOLDOWN_MINUTES, cooldownMinutes)
        }
        startActivity(intent)
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "FocusGuard Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Monitors foreground apps to enforce blocking rules"
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FocusGuard Active")
            .setContentText("Monitoring apps for focus enforcement")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }
}
