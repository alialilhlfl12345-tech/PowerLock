package com.powerlock.security

import com.powerlock.security.model.BiometricStatus
import com.powerlock.security.model.DeviceSecuritySnapshot
import com.powerlock.security.model.DiagnosticStatus
import com.powerlock.security.model.FixAction
import com.powerlock.security.model.SecuritySettings
import com.powerlock.security.security.SecurityDiagnosticsRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityDiagnosticsRunnerTest {

    @Test
    fun reportsFailuresAndFixActionsWhenUnconfigured() {
        val snapshot = DeviceSecuritySnapshot(
            androidRelease = "10",
            sdkInt = 29,
            manufacturer = "Test",
            model = "Device",
            securityPatch = "2024-01-01",
            isDeviceSecure = false,
            isDeviceLocked = false,
            biometricStatus = BiometricStatus.NOT_ENROLLED,
            isDeviceAdminActive = false,
            isDeviceOwnerActive = false,
            areNotificationsEnabled = false,
            isNotificationPermissionGranted = false,
            isIgnoringBatteryOptimizations = false,
            isGuardServiceRunning = false,
            isSafeBootBlockedByPolicy = false,
            isFactoryResetBlockedByPolicy = false,
            isDirectBootStorageActive = true,
            supportsPerAppLocales = false,
            supportsStrongBiometricWithCredential = false
        )
        val settings = SecuritySettings(isProtectionEnabled = false)

        val checks = SecurityDiagnosticsRunner.run(snapshot, settings)
        val byId = checks.associateBy { it.id }

        assertEquals(DiagnosticStatus.FAIL, byId["protection_mode"]?.status)
        assertEquals(FixAction.ENABLE_PROTECTION, byId["protection_mode"]?.fixAction)

        assertEquals(DiagnosticStatus.FAIL, byId["screen_lock"]?.status)
        assertEquals(FixAction.SETUP_SCREEN_LOCK, byId["screen_lock"]?.fixAction)

        assertEquals(DiagnosticStatus.WARNING, byId["biometric"]?.status)
        assertEquals(FixAction.SETUP_BIOMETRIC, byId["biometric"]?.fixAction)

        assertEquals(DiagnosticStatus.WARNING, byId["device_admin"]?.status)
        assertEquals(DiagnosticStatus.UNSUPPORTED, byId["device_owner"]?.status)
        assertEquals(DiagnosticStatus.WARNING, byId["notifications"]?.status)
        assertEquals(DiagnosticStatus.WARNING, byId["battery_optimization"]?.status)
        assertEquals(DiagnosticStatus.PASS, byId["direct_boot"]?.status)
        assertEquals(DiagnosticStatus.WARNING, byId["guard_passcode"]?.status)
        assertEquals(FixAction.SETUP_GUARD_PASSCODE, byId["guard_passcode"]?.fixAction)
        assertEquals(DiagnosticStatus.UNSUPPORTED, byId["intruder_camera"]?.status)
    }

    @Test
    fun reportsAllPassWhenFullyConfiguredAsDeviceOwner() {
        val snapshot = DeviceSecuritySnapshot(
            androidRelease = "15",
            sdkInt = 35,
            manufacturer = "Test",
            model = "OwnerDevice",
            securityPatch = "2026-12-01",
            isDeviceSecure = true,
            isDeviceLocked = false,
            biometricStatus = BiometricStatus.READY_STRONG,
            isDeviceAdminActive = true,
            isDeviceOwnerActive = true,
            areNotificationsEnabled = true,
            isNotificationPermissionGranted = true,
            isIgnoringBatteryOptimizations = true,
            isGuardServiceRunning = true,
            isSafeBootBlockedByPolicy = true,
            isFactoryResetBlockedByPolicy = true,
            isDirectBootStorageActive = true,
            supportsPerAppLocales = true,
            supportsStrongBiometricWithCredential = true,
            isCameraPermissionGranted = true,
            hasFrontCamera = true
        )
        val settings = SecuritySettings(
            isProtectionEnabled = true,
            hasGuardPasscode = true
        )

        val checks = SecurityDiagnosticsRunner.run(snapshot, settings)
        assertTrue(checks.all { it.status == DiagnosticStatus.PASS })
    }
}
