package com.powerlock.security.admin

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.UserHandle
import com.powerlock.security.PowerLockApp
import com.powerlock.security.R
import com.powerlock.security.data.SecurityRepository
import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.security.NotificationHelper

/**
 * Official Android Device Administrator & Device Owner receiver.
 * Logs real admin state transitions and system unlock failure events (via watch-login).
 */
class PowerLockDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        val repo = PowerLockApp.repository(context)
        repo.logEvent(
            category = EventCategory.POLICY,
            severity = EventSeverity.SUCCESS,
            code = SecurityRepository.EventCodes.DEVICE_ADMIN_ENABLED,
            detail = "Official Device Admin activated"
        )
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val repo = PowerLockApp.repository(context)
        repo.logEvent(
            category = EventCategory.ALERT,
            severity = EventSeverity.CRITICAL,
            code = SecurityRepository.EventCodes.DEVICE_ADMIN_DISABLE_REQUESTED,
            detail = "System prompt opened to revoke Device Admin"
        )
        if (repo.settings.value.notifyOnDisable) {
            NotificationHelper.postSecurityAlert(
                context = context,
                title = context.getString(R.string.alert_admin_disable_title),
                message = context.getString(R.string.alert_admin_disable_message),
                alertIdOffset = 20
            )
        }
        return context.getString(R.string.device_admin_disable_warning)
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        val repo = PowerLockApp.repository(context)
        repo.logEvent(
            category = EventCategory.ALERT,
            severity = EventSeverity.CRITICAL,
            code = SecurityRepository.EventCodes.DEVICE_ADMIN_DISABLED,
            detail = "Device Admin was revoked"
        )
        if (repo.settings.value.notifyOnDisable) {
            NotificationHelper.postSecurityAlert(
                context = context,
                title = context.getString(R.string.alert_admin_disabled_title),
                message = context.getString(R.string.alert_admin_disabled_message),
                alertIdOffset = 21
            )
        }
    }

    @Deprecated("Deprecated in API 30, kept for Android 10 (API 29) watch-login support")
    override fun onPasswordFailed(context: Context, intent: Intent) {
        super.onPasswordFailed(context, intent)
        handleSystemPasswordFailed(context)
    }

    override fun onPasswordFailed(context: Context, intent: Intent, user: UserHandle) {
        super.onPasswordFailed(context, intent, user)
        handleSystemPasswordFailed(context)
    }

    private fun handleSystemPasswordFailed(context: Context) {
        val repo = PowerLockApp.repository(context)
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
        val failedCount = runCatching { dpm?.currentFailedPasswordAttempts ?: 0 }.getOrDefault(0)
        repo.logEvent(
            category = EventCategory.ALERT,
            severity = EventSeverity.WARNING,
            code = SecurityRepository.EventCodes.SYSTEM_LOGIN_FAILED,
            detail = "failed_attempts=$failedCount"
        )
        val settings = repo.settings.value
        if (settings.notifyOnDisable && failedCount >= settings.failedAuthThreshold) {
            NotificationHelper.postSecurityAlert(
                context = context,
                title = context.getString(R.string.alert_failed_unlock_title),
                message = context.getString(R.string.alert_failed_unlock_message, failedCount),
                alertIdOffset = 30
            )
        }
    }

    @Deprecated("Deprecated in API 30, kept for Android 10 (API 29) watch-login support")
    override fun onPasswordSucceeded(context: Context, intent: Intent) {
        super.onPasswordSucceeded(context, intent)
        handleSystemPasswordSucceeded(context)
    }

    override fun onPasswordSucceeded(context: Context, intent: Intent, user: UserHandle) {
        super.onPasswordSucceeded(context, intent, user)
        handleSystemPasswordSucceeded(context)
    }

    private fun handleSystemPasswordSucceeded(context: Context) {
        val repo = PowerLockApp.repository(context)
        repo.logEvent(
            category = EventCategory.AUTH,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.SYSTEM_LOGIN_SUCCEEDED,
            detail = "Keyguard unlocked"
        )
    }
}
