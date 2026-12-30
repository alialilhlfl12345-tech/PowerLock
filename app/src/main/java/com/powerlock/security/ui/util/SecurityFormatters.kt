package com.powerlock.security.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.powerlock.security.R
import com.powerlock.security.data.SecurityRepository
import com.powerlock.security.model.BiometricStatus
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.model.ProtectionTier
import com.powerlock.security.model.RiskLevel
import com.powerlock.security.security.AuthManager
import com.powerlock.security.ui.theme.PowerLockColors
import java.text.DateFormat
import java.util.Date

fun protectionAccentColor(isEnabled: Boolean, tier: ProtectionTier): Color {
    if (!isEnabled) return PowerLockColors.AlertRed
    return when (tier) {
        ProtectionTier.MAXIMUM -> PowerLockColors.VerifiedMint
        ProtectionTier.HIGH -> PowerLockColors.ElectricBlue
        ProtectionTier.MEDIUM -> PowerLockColors.ElectricBlue
        ProtectionTier.LOW -> PowerLockColors.WarningAmber
        ProtectionTier.CRITICAL -> PowerLockColors.AlertRed
    }
}

fun riskLevelColor(riskLevel: RiskLevel): Color {
    return when (riskLevel) {
        RiskLevel.LOW -> PowerLockColors.VerifiedMint
        RiskLevel.MEDIUM -> PowerLockColors.ElectricBlue
        RiskLevel.HIGH -> PowerLockColors.WarningAmber
        RiskLevel.CRITICAL -> PowerLockColors.AlertRed
    }
}

@Composable
fun riskLevelLabel(riskLevel: RiskLevel): String {
    return when (riskLevel) {
        RiskLevel.LOW -> stringResource(R.string.risk_low)
        RiskLevel.MEDIUM -> stringResource(R.string.risk_medium)
        RiskLevel.HIGH -> stringResource(R.string.risk_high)
        RiskLevel.CRITICAL -> stringResource(R.string.risk_critical)
    }
}

@Composable
fun tierLabel(tier: ProtectionTier): String {
    return when (tier) {
        ProtectionTier.MAXIMUM -> stringResource(R.string.tier_maximum)
        ProtectionTier.HIGH -> stringResource(R.string.tier_high)
        ProtectionTier.MEDIUM -> stringResource(R.string.tier_medium)
        ProtectionTier.LOW -> stringResource(R.string.tier_low)
        ProtectionTier.CRITICAL -> stringResource(R.string.tier_critical)
    }
}

@Composable
fun biometricLabel(status: BiometricStatus): String {
    return when (status) {
        BiometricStatus.READY_STRONG -> stringResource(R.string.bio_ready_strong)
        BiometricStatus.READY_WEAK -> stringResource(R.string.bio_ready_weak)
        BiometricStatus.NOT_ENROLLED -> stringResource(R.string.bio_not_enrolled)
        BiometricStatus.NO_HARDWARE -> stringResource(R.string.bio_no_hardware)
        BiometricStatus.HW_UNAVAILABLE -> stringResource(R.string.bio_hw_unavailable)
        BiometricStatus.UNAVAILABLE -> stringResource(R.string.bio_unavailable)
    }
}

@Composable
fun authMethodLabel(method: String): String {
    return when (method) {
        AuthManager.METHOD_BIOMETRIC -> stringResource(R.string.auth_method_biometric)
        AuthManager.METHOD_DEVICE_CREDENTIAL -> stringResource(R.string.auth_method_credential)
        AuthManager.METHOD_VERIFIED -> stringResource(R.string.auth_method_verified)
        "GUARD_PASSCODE" -> stringResource(R.string.auth_method_guard_passcode)
        else -> stringResource(R.string.status_never)
    }
}

fun formatTimestamp(timestamp: Long): String {
    if (timestamp <= 0L) return "—"
    return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM).format(Date(timestamp))
}

fun eventSeverityColor(severity: EventSeverity): Color {
    return when (severity) {
        EventSeverity.SUCCESS -> PowerLockColors.VerifiedMint
        EventSeverity.INFO -> PowerLockColors.ElectricBlue
        EventSeverity.WARNING -> PowerLockColors.WarningAmber
        EventSeverity.CRITICAL -> PowerLockColors.AlertRed
    }
}

@Composable
fun eventCodeTitle(code: String): String {
    return when (code) {
        SecurityRepository.EventCodes.PROTECTION_ENABLED -> stringResource(R.string.evt_protection_enabled)
        SecurityRepository.EventCodes.PROTECTION_DISABLED -> stringResource(R.string.evt_protection_disabled)
        SecurityRepository.EventCodes.SERVICE_STARTED -> stringResource(R.string.evt_service_started)
        SecurityRepository.EventCodes.SERVICE_STOPPED -> stringResource(R.string.evt_service_stopped)
        SecurityRepository.EventCodes.AUTH_SUCCESS -> stringResource(R.string.evt_auth_success)
        SecurityRepository.EventCodes.AUTH_FAILED -> stringResource(R.string.evt_auth_failed)
        SecurityRepository.EventCodes.AUTH_CANCELLED -> stringResource(R.string.evt_auth_cancelled)
        SecurityRepository.EventCodes.AUTH_LOCKOUT -> stringResource(R.string.evt_auth_lockout)
        SecurityRepository.EventCodes.GUARD_UNLOCK_SUCCESS -> stringResource(R.string.evt_guard_unlock_success)
        SecurityRepository.EventCodes.GUARD_UNLOCK_FAILED -> stringResource(R.string.evt_guard_unlock_failed)
        SecurityRepository.EventCodes.INTRUDER_PHOTO_CAPTURED -> stringResource(R.string.evt_intruder_photo_captured)
        SecurityRepository.EventCodes.INTRUDER_PHOTO_NO_FACE -> stringResource(R.string.evt_intruder_photo_no_face)
        SecurityRepository.EventCodes.INTRUDER_CAPTURE_SKIPPED -> stringResource(R.string.evt_intruder_capture_skipped)
        SecurityRepository.EventCodes.ALARM_TRIGGERED -> stringResource(R.string.evt_alarm_triggered)
        SecurityRepository.EventCodes.PHOTO_DELETED -> stringResource(R.string.evt_photo_deleted)
        SecurityRepository.EventCodes.ALL_PHOTOS_DELETED -> stringResource(R.string.evt_all_photos_deleted)
        SecurityRepository.EventCodes.PASSCODE_UPDATED -> stringResource(R.string.evt_passcode_updated)
        SecurityRepository.EventCodes.PASSCODE_REMOVED -> stringResource(R.string.evt_passcode_removed)
        SecurityRepository.EventCodes.EMERGENCY_LOCK -> stringResource(R.string.evt_emergency_lock)
        SecurityRepository.EventCodes.FAILED_AUTH_AUTO_LOCK -> stringResource(R.string.evt_failed_auth_auto_lock)
        SecurityRepository.EventCodes.SYSTEM_LOGIN_FAILED -> stringResource(R.string.evt_system_login_failed)
        SecurityRepository.EventCodes.SYSTEM_LOGIN_SUCCEEDED -> stringResource(R.string.evt_system_login_succeeded)
        SecurityRepository.EventCodes.DEVICE_ADMIN_ENABLED -> stringResource(R.string.evt_admin_enabled)
        SecurityRepository.EventCodes.DEVICE_ADMIN_DISABLE_REQUESTED -> stringResource(R.string.evt_admin_disable_requested)
        SecurityRepository.EventCodes.DEVICE_ADMIN_DISABLED -> stringResource(R.string.evt_admin_disabled)
        SecurityRepository.EventCodes.DEVICE_OWNER_POLICY_UPDATED -> stringResource(R.string.evt_owner_policy_updated)
        SecurityRepository.EventCodes.DEVICE_OWNER_POLICY_ERROR -> stringResource(R.string.evt_owner_policy_error)
        SecurityRepository.EventCodes.BOOT_COMPLETED -> stringResource(R.string.evt_boot_completed)
        SecurityRepository.EventCodes.LOCKED_BOOT_COMPLETED -> stringResource(R.string.evt_locked_boot_completed)
        SecurityRepository.EventCodes.SHUTDOWN_DETECTED -> stringResource(R.string.evt_shutdown_detected)
        SecurityRepository.EventCodes.SCREEN_OFF -> stringResource(R.string.evt_screen_off)
        SecurityRepository.EventCodes.USER_PRESENT -> stringResource(R.string.evt_user_present)
        SecurityRepository.EventCodes.PACKAGE_REPLACED -> stringResource(R.string.evt_package_replaced)
        SecurityRepository.EventCodes.SETTINGS_CHANGED -> stringResource(R.string.evt_settings_changed)
        SecurityRepository.EventCodes.DIAGNOSTIC_RUN -> stringResource(R.string.evt_diagnostic_run)
        SecurityRepository.EventCodes.LOG_CLEARED -> stringResource(R.string.evt_log_cleared)
        else -> code
    }
}

@Composable
fun diagString(key: String): String {
    return when (key) {
        "diag_protection_mode" -> stringResource(R.string.diag_protection_mode)
        "diag_protection_mode_pass" -> stringResource(R.string.diag_protection_mode_pass)
        "diag_protection_mode_fail" -> stringResource(R.string.diag_protection_mode_fail)
        "diag_screen_lock" -> stringResource(R.string.diag_screen_lock)
        "diag_screen_lock_pass" -> stringResource(R.string.diag_screen_lock_pass)
        "diag_screen_lock_fail" -> stringResource(R.string.diag_screen_lock_fail)
        "diag_biometric" -> stringResource(R.string.diag_biometric)
        "diag_biometric_strong" -> stringResource(R.string.diag_biometric_strong)
        "diag_biometric_weak" -> stringResource(R.string.diag_biometric_weak)
        "diag_biometric_not_enrolled" -> stringResource(R.string.diag_biometric_not_enrolled)
        "diag_biometric_unavailable" -> stringResource(R.string.diag_biometric_unavailable)
        "diag_device_admin" -> stringResource(R.string.diag_device_admin)
        "diag_device_admin_pass" -> stringResource(R.string.diag_device_admin_pass)
        "diag_device_admin_warn" -> stringResource(R.string.diag_device_admin_warn)
        "diag_device_owner" -> stringResource(R.string.diag_device_owner)
        "diag_device_owner_pass" -> stringResource(R.string.diag_device_owner_pass)
        "diag_device_owner_standard" -> stringResource(R.string.diag_device_owner_standard)
        "diag_guard_service" -> stringResource(R.string.diag_guard_service)
        "diag_guard_service_pass" -> stringResource(R.string.diag_guard_service_pass)
        "diag_guard_service_fail" -> stringResource(R.string.diag_guard_service_fail)
        "diag_guard_service_warn" -> stringResource(R.string.diag_guard_service_warn)
        "diag_notifications" -> stringResource(R.string.diag_notifications)
        "diag_notifications_pass" -> stringResource(R.string.diag_notifications_pass)
        "diag_notifications_warn" -> stringResource(R.string.diag_notifications_warn)
        "diag_battery" -> stringResource(R.string.diag_battery)
        "diag_battery_pass" -> stringResource(R.string.diag_battery_pass)
        "diag_battery_warn" -> stringResource(R.string.diag_battery_warn)
        "diag_direct_boot" -> stringResource(R.string.diag_direct_boot)
        "diag_direct_boot_pass" -> stringResource(R.string.diag_direct_boot_pass)
        "diag_direct_boot_warn" -> stringResource(R.string.diag_direct_boot_warn)
        "diag_guard_passcode" -> stringResource(R.string.diag_guard_passcode)
        "diag_guard_passcode_pass" -> stringResource(R.string.diag_guard_passcode_pass)
        "diag_guard_passcode_warn" -> stringResource(R.string.diag_guard_passcode_warn)
        "diag_intruder_camera" -> stringResource(R.string.diag_intruder_camera)
        "diag_intruder_camera_pass" -> stringResource(R.string.diag_intruder_camera_pass)
        "diag_intruder_camera_warn" -> stringResource(R.string.diag_intruder_camera_warn)
        "diag_intruder_camera_unsupported" -> stringResource(R.string.diag_intruder_camera_unsupported)
        else -> key
    }
}
