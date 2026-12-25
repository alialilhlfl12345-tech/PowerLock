package com.powerlock.security.service

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.powerlock.security.PowerLockApp
import com.powerlock.security.data.SecurityRepository
import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.security.DeviceOwnerPolicyManager
import com.powerlock.security.security.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Persistent Foreground Guard Service using official `specialUse` type on Android 14+.
 * Monitors screen state, unlock events, and dynamic ACTION_SHUTDOWN broadcast while active.
 */
class PowerGuardService : Service() {

    private var screenEventReceiver: BroadcastReceiver? = null
    private var receiverRegistered = false

    override fun onCreate() {
        super.onCreate()
        _isRunning.value = true
        registerSystemEventMonitor()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopGuardSelf()
            return START_NOT_STICKY
        }

        val policyManager = DeviceOwnerPolicyManager(this)
        val notification = NotificationHelper.buildServiceNotification(
            context = this,
            isDeviceOwner = policyManager.isDeviceOwner
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NotificationHelper.NOTIFICATION_ID_SERVICE,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NotificationHelper.NOTIFICATION_ID_SERVICE, notification)
            }
        } catch (e: SecurityException) {
            stopGuardSelf()
            return START_NOT_STICKY
        } catch (e: IllegalStateException) {
            stopGuardSelf()
            return START_NOT_STICKY
        }

        PowerLockApp.repository(this).logEvent(
            category = EventCategory.PROTECTION,
            severity = EventSeverity.SUCCESS,
            code = SecurityRepository.EventCodes.SERVICE_STARTED,
            detail = if (policyManager.isDeviceOwner) "Device Owner mode" else "Standard mode"
        )

        return START_STICKY
    }

    override fun onDestroy() {
        unregisterSystemEventMonitor()
        _isRunning.value = false
        PowerLockApp.repository(this).logEvent(
            category = EventCategory.PROTECTION,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.SERVICE_STOPPED
        )
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopGuardSelf() {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        _isRunning.value = false
        stopSelf()
    }

    private fun registerSystemEventMonitor() {
        if (receiverRegistered) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val repo = PowerLockApp.repository(context)
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        repo.logEvent(
                            category = EventCategory.SYSTEM,
                            severity = EventSeverity.INFO,
                            code = SecurityRepository.EventCodes.SCREEN_OFF
                        )
                    }
                    Intent.ACTION_USER_PRESENT -> {
                        repo.logEvent(
                            category = EventCategory.AUTH,
                            severity = EventSeverity.INFO,
                            code = SecurityRepository.EventCodes.USER_PRESENT
                        )
                    }
                    Intent.ACTION_SHUTDOWN -> {
                        repo.logEvent(
                            category = EventCategory.ALERT,
                            severity = EventSeverity.CRITICAL,
                            code = SecurityRepository.EventCodes.SHUTDOWN_DETECTED,
                            detail = "OS ACTION_SHUTDOWN broadcast received"
                        )
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SHUTDOWN)
        }
        ContextCompat.registerReceiver(
            this,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        screenEventReceiver = receiver
        receiverRegistered = true
    }

    private fun unregisterSystemEventMonitor() {
        if (!receiverRegistered) return
        runCatching { screenEventReceiver?.let { unregisterReceiver(it) } }
        screenEventReceiver = null
        receiverRegistered = false
    }

    companion object {
        const val ACTION_START = "com.powerlock.security.action.START_GUARD"
        const val ACTION_STOP = "com.powerlock.security.action.STOP_GUARD"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        /**
         * Safely starts PowerGuardService while respecting Android 12+ background FGS limits.
         * Returns true if start request succeeded, false if blocked by OS restrictions.
         */
        fun start(context: Context): Boolean {
            val intent = Intent(context, PowerGuardService::class.java).apply {
                action = ACTION_START
            }
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (e: SecurityException) {
                false
            } catch (e: IllegalStateException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                    false
                } else {
                    false
                }
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, PowerGuardService::class.java))
            }
        }
    }
}
