package com.powerlock.security.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.powerlock.security.PowerLockApp
import com.powerlock.security.R
import com.powerlock.security.data.SecurityRepository
import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.security.NotificationHelper
import com.powerlock.security.service.PowerGuardService

/**
 * Direct-Boot-aware receiver that logs boot/shutdown events and automatically restores
 * PowerGuardService after reboot when enabled by the user.
 */
class BootAndShutdownReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val repo = PowerLockApp.repository(context)
        repo.refreshFromDisk()
        val settings = repo.settings.value

        when (action) {
            Intent.ACTION_LOCKED_BOOT_COMPLETED -> {
                repo.logEvent(
                    category = EventCategory.SYSTEM,
                    severity = EventSeverity.WARNING,
                    code = SecurityRepository.EventCodes.LOCKED_BOOT_COMPLETED,
                    detail = "Device rebooted (Direct Boot stage)"
                )
                if (settings.isProtectionEnabled && settings.autoStartOnBoot) {
                    PowerGuardService.start(context)
                }
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                repo.logEvent(
                    category = EventCategory.SYSTEM,
                    severity = EventSeverity.INFO,
                    code = SecurityRepository.EventCodes.BOOT_COMPLETED,
                    detail = "Device unlocked after reboot"
                )
                if (settings.isProtectionEnabled && settings.autoStartOnBoot) {
                    val started = PowerGuardService.start(context)
                    if (!started && settings.notifyOnDisable) {
                        NotificationHelper.postSecurityAlert(
                            context = context,
                            title = context.getString(R.string.alert_autostart_blocked_title),
                            message = context.getString(R.string.alert_autostart_blocked_message),
                            alertIdOffset = 40
                        )
                    }
                }
            }
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                repo.logEvent(
                    category = EventCategory.SYSTEM,
                    severity = EventSeverity.INFO,
                    code = SecurityRepository.EventCodes.PACKAGE_REPLACED,
                    detail = "App updated"
                )
                if (settings.isProtectionEnabled && settings.autoStartOnBoot) {
                    PowerGuardService.start(context)
                }
            }
            Intent.ACTION_SHUTDOWN -> {
                repo.logEvent(
                    category = EventCategory.ALERT,
                    severity = EventSeverity.CRITICAL,
                    code = SecurityRepository.EventCodes.SHUTDOWN_DETECTED,
                    detail = "Device shutdown broadcast received"
                )
            }
        }
    }
}
