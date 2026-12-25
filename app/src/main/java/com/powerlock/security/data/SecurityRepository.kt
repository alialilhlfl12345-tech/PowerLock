package com.powerlock.security.data

import android.content.Context
import android.content.SharedPreferences
import com.powerlock.security.core.EventLogCodec
import com.powerlock.security.model.AppLanguage
import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.model.SecurityEvent
import com.powerlock.security.model.SecuritySettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Direct-Boot-aware persistent repository using device-protected storage
 * so boot receivers (`LOCKED_BOOT_COMPLETED`) can safely read protection settings
 * and record boot events before the first unlock after reboot.
 *
 * IMPORTANT: Never stores user PIN, Pattern, Password, or biometric data.
 */
class SecurityRepository(context: Context) {

    private val appContext: Context = context.applicationContext
    private val storageContext: Context = appContext.createDeviceProtectedStorageContext()

    val isUsingDirectBootStorage: Boolean
        get() = storageContext.isDeviceProtectedStorage

    private val prefs: SharedPreferences =
        storageContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val lock = Any()

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<SecuritySettings> = _settings.asStateFlow()

    private val _events = MutableStateFlow(readEvents())
    val events: StateFlow<List<SecurityEvent>> = _events.asStateFlow()

    private fun readSettings(): SecuritySettings {
        return SecuritySettings(
            isProtectionEnabled = prefs.getBoolean(KEY_PROTECTION_ENABLED, false),
            autoStartOnBoot = prefs.getBoolean(KEY_AUTO_START_ON_BOOT, true),
            notifyOnDisable = prefs.getBoolean(KEY_NOTIFY_ON_DISABLE, true),
            lockOnFailedAuth = prefs.getBoolean(KEY_LOCK_ON_FAILED_AUTH, false),
            failedAuthThreshold = prefs.getInt(KEY_FAILED_AUTH_THRESHOLD, 3).coerceIn(2, 10),
            disallowSafeBoot = prefs.getBoolean(KEY_DISALLOW_SAFE_BOOT, false),
            disallowFactoryReset = prefs.getBoolean(KEY_DISALLOW_FACTORY_RESET, false),
            appLanguage = AppLanguage.fromTag(prefs.getString(KEY_APP_LANGUAGE, "")),
            lastVerificationTimestamp = prefs.getLong(KEY_LAST_VERIFICATION_TS, 0L),
            lastVerificationMethod = prefs.getString(KEY_LAST_VERIFICATION_METHOD, "").orEmpty(),
            consecutiveFailedAttempts = prefs.getInt(KEY_CONSECUTIVE_FAILED, 0).coerceAtLeast(0)
        )
    }

    private fun readEvents(): List<SecurityEvent> {
        return EventLogCodec.decode(prefs.getString(KEY_EVENT_LOG, null))
    }

    fun updateSettings(transform: (SecuritySettings) -> SecuritySettings): SecuritySettings {
        synchronized(lock) {
            val updated = transform(_settings.value)
            prefs.edit()
                .putBoolean(KEY_PROTECTION_ENABLED, updated.isProtectionEnabled)
                .putBoolean(KEY_AUTO_START_ON_BOOT, updated.autoStartOnBoot)
                .putBoolean(KEY_NOTIFY_ON_DISABLE, updated.notifyOnDisable)
                .putBoolean(KEY_LOCK_ON_FAILED_AUTH, updated.lockOnFailedAuth)
                .putInt(KEY_FAILED_AUTH_THRESHOLD, updated.failedAuthThreshold.coerceIn(2, 10))
                .putBoolean(KEY_DISALLOW_SAFE_BOOT, updated.disallowSafeBoot)
                .putBoolean(KEY_DISALLOW_FACTORY_RESET, updated.disallowFactoryReset)
                .putString(KEY_APP_LANGUAGE, updated.appLanguage.tag)
                .putLong(KEY_LAST_VERIFICATION_TS, updated.lastVerificationTimestamp)
                .putString(KEY_LAST_VERIFICATION_METHOD, updated.lastVerificationMethod)
                .putInt(KEY_CONSECUTIVE_FAILED, updated.consecutiveFailedAttempts.coerceAtLeast(0))
                .commit()
            _settings.value = updated
            return updated
        }
    }

    fun recordVerificationSuccess(method: String) {
        updateSettings {
            it.copy(
                lastVerificationTimestamp = System.currentTimeMillis(),
                lastVerificationMethod = method,
                consecutiveFailedAttempts = 0
            )
        }
        logEvent(
            category = EventCategory.AUTH,
            severity = EventSeverity.SUCCESS,
            code = EventCodes.AUTH_SUCCESS,
            detail = method
        )
    }

    fun recordVerificationFailure(reason: String, code: String = EventCodes.AUTH_FAILED): Int {
        val updated = updateSettings {
            it.copy(consecutiveFailedAttempts = it.consecutiveFailedAttempts + 1)
        }
        logEvent(
            category = EventCategory.AUTH,
            severity = EventSeverity.WARNING,
            code = code,
            detail = reason
        )
        return updated.consecutiveFailedAttempts
    }

    fun logEvent(
        category: EventCategory,
        severity: EventSeverity,
        code: String,
        detail: String = ""
    ) {
        synchronized(lock) {
            val newEvent = SecurityEvent(
                id = UUID.randomUUID().toString(),
                timestamp = System.currentTimeMillis(),
                category = category,
                severity = severity,
                code = code,
                detail = detail.take(180)
            )
            val updated = (listOf(newEvent) + _events.value).take(EventLogCodec.MAX_EVENTS)
            prefs.edit()
                .putString(KEY_EVENT_LOG, EventLogCodec.encode(updated))
                .commit()
            _events.value = updated
        }
    }

    fun clearEvents() {
        synchronized(lock) {
            prefs.edit()
                .remove(KEY_EVENT_LOG)
                .commit()
            _events.value = emptyList()
        }
        logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = EventCodes.LOG_CLEARED
        )
    }

    fun refreshFromDisk() {
        synchronized(lock) {
            _settings.value = readSettings()
            _events.value = readEvents()
        }
    }

    object EventCodes {
        const val PROTECTION_ENABLED = "PROTECTION_ENABLED"
        const val PROTECTION_DISABLED = "PROTECTION_DISABLED"
        const val SERVICE_STARTED = "SERVICE_STARTED"
        const val SERVICE_STOPPED = "SERVICE_STOPPED"
        const val AUTH_SUCCESS = "AUTH_SUCCESS"
        const val AUTH_FAILED = "AUTH_FAILED"
        const val AUTH_CANCELLED = "AUTH_CANCELLED"
        const val AUTH_LOCKOUT = "AUTH_LOCKOUT"
        const val EMERGENCY_LOCK = "EMERGENCY_LOCK"
        const val FAILED_AUTH_AUTO_LOCK = "FAILED_AUTH_AUTO_LOCK"
        const val SYSTEM_LOGIN_FAILED = "SYSTEM_LOGIN_FAILED"
        const val SYSTEM_LOGIN_SUCCEEDED = "SYSTEM_LOGIN_SUCCEEDED"
        const val DEVICE_ADMIN_ENABLED = "DEVICE_ADMIN_ENABLED"
        const val DEVICE_ADMIN_DISABLE_REQUESTED = "DEVICE_ADMIN_DISABLE_REQUESTED"
        const val DEVICE_ADMIN_DISABLED = "DEVICE_ADMIN_DISABLED"
        const val DEVICE_OWNER_POLICY_UPDATED = "DEVICE_OWNER_POLICY_UPDATED"
        const val DEVICE_OWNER_POLICY_ERROR = "DEVICE_OWNER_POLICY_ERROR"
        const val BOOT_COMPLETED = "BOOT_COMPLETED"
        const val LOCKED_BOOT_COMPLETED = "LOCKED_BOOT_COMPLETED"
        const val SHUTDOWN_DETECTED = "SHUTDOWN_DETECTED"
        const val SCREEN_OFF = "SCREEN_OFF"
        const val USER_PRESENT = "USER_PRESENT"
        const val PACKAGE_REPLACED = "PACKAGE_REPLACED"
        const val SETTINGS_CHANGED = "SETTINGS_CHANGED"
        const val DIAGNOSTIC_RUN = "DIAGNOSTIC_RUN"
        const val LOG_CLEARED = "LOG_CLEARED"
    }

    companion object {
        private const val PREFS_NAME = "powerlock_device_protected_prefs"
        private const val KEY_PROTECTION_ENABLED = "protection_enabled"
        private const val KEY_AUTO_START_ON_BOOT = "auto_start_on_boot"
        private const val KEY_NOTIFY_ON_DISABLE = "notify_on_disable"
        private const val KEY_LOCK_ON_FAILED_AUTH = "lock_on_failed_auth"
        private const val KEY_FAILED_AUTH_THRESHOLD = "failed_auth_threshold"
        private const val KEY_DISALLOW_SAFE_BOOT = "disallow_safe_boot"
        private const val KEY_DISALLOW_FACTORY_RESET = "disallow_factory_reset"
        private const val KEY_APP_LANGUAGE = "app_language"
        private const val KEY_LAST_VERIFICATION_TS = "last_verification_ts"
        private const val KEY_LAST_VERIFICATION_METHOD = "last_verification_method"
        private const val KEY_CONSECUTIVE_FAILED = "consecutive_failed_attempts"
        private const val KEY_EVENT_LOG = "audit_event_log_json"
    }
}
