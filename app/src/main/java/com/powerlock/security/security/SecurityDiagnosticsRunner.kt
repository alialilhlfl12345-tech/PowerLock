package com.powerlock.security.security

import com.powerlock.security.model.BiometricStatus
import com.powerlock.security.model.DeviceSecuritySnapshot
import com.powerlock.security.model.DiagnosticCheck
import com.powerlock.security.model.DiagnosticStatus
import com.powerlock.security.model.FixAction
import com.powerlock.security.model.SecuritySettings

/**
 * Produces real, verifiable diagnostic checks from the live OS snapshot.
 */
object SecurityDiagnosticsRunner {

    fun run(
        snapshot: DeviceSecuritySnapshot,
        settings: SecuritySettings
    ): List<DiagnosticCheck> {
        return listOf(
            DiagnosticCheck(
                id = "protection_mode",
                titleResKey = "diag_protection_mode",
                status = if (settings.isProtectionEnabled) DiagnosticStatus.PASS else DiagnosticStatus.FAIL,
                detailResKey = if (settings.isProtectionEnabled) "diag_protection_mode_pass" else "diag_protection_mode_fail",
                fixAction = if (settings.isProtectionEnabled) FixAction.NONE else FixAction.ENABLE_PROTECTION
            ),
            DiagnosticCheck(
                id = "screen_lock",
                titleResKey = "diag_screen_lock",
                status = if (snapshot.isDeviceSecure) DiagnosticStatus.PASS else DiagnosticStatus.FAIL,
                detailResKey = if (snapshot.isDeviceSecure) "diag_screen_lock_pass" else "diag_screen_lock_fail",
                fixAction = if (snapshot.isDeviceSecure) FixAction.NONE else FixAction.SETUP_SCREEN_LOCK
            ),
            DiagnosticCheck(
                id = "biometric",
                titleResKey = "diag_biometric",
                status = when (snapshot.biometricStatus) {
                    BiometricStatus.READY_STRONG, BiometricStatus.READY_WEAK -> DiagnosticStatus.PASS
                    BiometricStatus.NOT_ENROLLED -> DiagnosticStatus.WARNING
                    BiometricStatus.NO_HARDWARE,
                    BiometricStatus.HW_UNAVAILABLE,
                    BiometricStatus.UNAVAILABLE -> DiagnosticStatus.UNSUPPORTED
                },
                detailResKey = when (snapshot.biometricStatus) {
                    BiometricStatus.READY_STRONG -> "diag_biometric_strong"
                    BiometricStatus.READY_WEAK -> "diag_biometric_weak"
                    BiometricStatus.NOT_ENROLLED -> "diag_biometric_not_enrolled"
                    else -> "diag_biometric_unavailable"
                },
                fixAction = if (snapshot.biometricStatus == BiometricStatus.NOT_ENROLLED) {
                    FixAction.SETUP_BIOMETRIC
                } else {
                    FixAction.NONE
                }
            ),
            DiagnosticCheck(
                id = "device_admin",
                titleResKey = "diag_device_admin",
                status = if (snapshot.isDeviceAdminActive) DiagnosticStatus.PASS else DiagnosticStatus.WARNING,
                detailResKey = if (snapshot.isDeviceAdminActive) "diag_device_admin_pass" else "diag_device_admin_warn",
                fixAction = if (snapshot.isDeviceAdminActive) FixAction.NONE else FixAction.ACTIVATE_DEVICE_ADMIN
            ),
            DiagnosticCheck(
                id = "device_owner",
                titleResKey = "diag_device_owner",
                status = if (snapshot.isDeviceOwnerActive) DiagnosticStatus.PASS else DiagnosticStatus.UNSUPPORTED,
                detailResKey = if (snapshot.isDeviceOwnerActive) "diag_device_owner_pass" else "diag_device_owner_standard",
                fixAction = if (snapshot.isDeviceOwnerActive) FixAction.NONE else FixAction.VIEW_DEVICE_OWNER_GUIDE
            ),
            DiagnosticCheck(
                id = "foreground_service",
                titleResKey = "diag_guard_service",
                status = when {
                    snapshot.isGuardServiceRunning -> DiagnosticStatus.PASS
                    settings.isProtectionEnabled -> DiagnosticStatus.FAIL
                    else -> DiagnosticStatus.WARNING
                },
                detailResKey = when {
                    snapshot.isGuardServiceRunning -> "diag_guard_service_pass"
                    settings.isProtectionEnabled -> "diag_guard_service_fail"
                    else -> "diag_guard_service_warn"
                },
                fixAction = if (!snapshot.isGuardServiceRunning) FixAction.ENABLE_PROTECTION else FixAction.NONE
            ),
            DiagnosticCheck(
                id = "notifications",
                titleResKey = "diag_notifications",
                status = if (snapshot.areNotificationsEnabled && snapshot.isNotificationPermissionGranted) {
                    DiagnosticStatus.PASS
                } else {
                    DiagnosticStatus.WARNING
                },
                detailResKey = if (snapshot.areNotificationsEnabled && snapshot.isNotificationPermissionGranted) {
                    "diag_notifications_pass"
                } else {
                    "diag_notifications_warn"
                },
                fixAction = if (snapshot.areNotificationsEnabled && snapshot.isNotificationPermissionGranted) {
                    FixAction.NONE
                } else {
                    FixAction.ENABLE_NOTIFICATIONS
                }
            ),
            DiagnosticCheck(
                id = "battery_optimization",
                titleResKey = "diag_battery",
                status = if (snapshot.isIgnoringBatteryOptimizations) {
                    DiagnosticStatus.PASS
                } else {
                    DiagnosticStatus.WARNING
                },
                detailResKey = if (snapshot.isIgnoringBatteryOptimizations) {
                    "diag_battery_pass"
                } else {
                    "diag_battery_warn"
                },
                fixAction = if (snapshot.isIgnoringBatteryOptimizations) {
                    FixAction.NONE
                } else {
                    FixAction.IGNORE_BATTERY_OPTIMIZATION
                }
            ),
            DiagnosticCheck(
                id = "direct_boot",
                titleResKey = "diag_direct_boot",
                status = if (snapshot.isDirectBootStorageActive) DiagnosticStatus.PASS else DiagnosticStatus.WARNING,
                detailResKey = if (snapshot.isDirectBootStorageActive) "diag_direct_boot_pass" else "diag_direct_boot_warn"
            ),
            DiagnosticCheck(
                id = "guard_passcode",
                titleResKey = "diag_guard_passcode",
                status = if (settings.hasGuardPasscode) DiagnosticStatus.PASS else DiagnosticStatus.WARNING,
                detailResKey = if (settings.hasGuardPasscode) "diag_guard_passcode_pass" else "diag_guard_passcode_warn",
                fixAction = if (settings.hasGuardPasscode) FixAction.NONE else FixAction.SETUP_GUARD_PASSCODE
            ),
            DiagnosticCheck(
                id = "intruder_camera",
                titleResKey = "diag_intruder_camera",
                status = when {
                    !snapshot.hasFrontCamera -> DiagnosticStatus.UNSUPPORTED
                    snapshot.isCameraPermissionGranted -> DiagnosticStatus.PASS
                    else -> DiagnosticStatus.WARNING
                },
                detailResKey = when {
                    !snapshot.hasFrontCamera -> "diag_intruder_camera_unsupported"
                    snapshot.isCameraPermissionGranted -> "diag_intruder_camera_pass"
                    else -> "diag_intruder_camera_warn"
                },
                fixAction = if (snapshot.hasFrontCamera && !snapshot.isCameraPermissionGranted) {
                    FixAction.ENABLE_CAMERA
                } else {
                    FixAction.NONE
                }
            )
        )
    }
}
