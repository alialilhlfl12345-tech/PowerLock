package com.powerlock.security

import com.powerlock.security.core.ProtectionScoreCalculator
import com.powerlock.security.model.BiometricStatus
import com.powerlock.security.model.DeviceSecuritySnapshot
import com.powerlock.security.model.ProtectionTier
import com.powerlock.security.model.SecuritySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionScoreCalculatorTest {

    private fun baseSnapshot(
        isDeviceSecure: Boolean = true,
        biometricStatus: BiometricStatus = BiometricStatus.READY_STRONG,
        isAdmin: Boolean = false,
        isOwner: Boolean = false,
        notifEnabled: Boolean = true,
        notifPerm: Boolean = true,
        batteryExempt: Boolean = false,
        serviceRunning: Boolean = false
    ) = DeviceSecuritySnapshot(
        androidRelease = "15",
        sdkInt = 35,
        manufacturer = "Google",
        model = "Pixel",
        securityPatch = "2026-12-01",
        isDeviceSecure = isDeviceSecure,
        isDeviceLocked = false,
        biometricStatus = biometricStatus,
        isDeviceAdminActive = isAdmin,
        isDeviceOwnerActive = isOwner,
        areNotificationsEnabled = notifEnabled,
        isNotificationPermissionGranted = notifPerm,
        isIgnoringBatteryOptimizations = batteryExempt,
        isGuardServiceRunning = serviceRunning,
        isSafeBootBlockedByPolicy = isOwner,
        isFactoryResetBlockedByPolicy = isOwner,
        isDirectBootStorageActive = true,
        supportsPerAppLocales = true,
        supportsStrongBiometricWithCredential = true
    )

    @Test
    fun maximumScoreWhenAllControlsAndDeviceOwnerAreActive() {
        val snapshot = baseSnapshot(
            isDeviceSecure = true,
            biometricStatus = BiometricStatus.READY_STRONG,
            isAdmin = true,
            isOwner = true,
            notifEnabled = true,
            notifPerm = true,
            batteryExempt = true,
            serviceRunning = true
        )
        val settings = SecuritySettings(
            isProtectionEnabled = true,
            autoStartOnBoot = true,
            notifyOnDisable = true
        )

        val result = ProtectionScoreCalculator.calculate(snapshot, settings)
        assertEquals(100, result.score)
        assertEquals(ProtectionTier.MAXIMUM, result.tier)
        assertEquals(8, result.activeControlsCount)
    }

    @Test
    fun highTierWithoutDeviceOwnerWhenStandardControlsActive() {
        val snapshot = baseSnapshot(
            isDeviceSecure = true,
            biometricStatus = BiometricStatus.READY_STRONG,
            isAdmin = true,
            isOwner = false,
            notifEnabled = true,
            notifPerm = true,
            batteryExempt = true,
            serviceRunning = true
        )
        val settings = SecuritySettings(
            isProtectionEnabled = true,
            autoStartOnBoot = true,
            notifyOnDisable = true
        )

        val result = ProtectionScoreCalculator.calculate(snapshot, settings)
        assertEquals(85, result.score)
        assertEquals(ProtectionTier.HIGH, result.tier)
    }

    @Test
    fun disabledProtectionCapsTierAtLowOrCritical() {
        val snapshot = baseSnapshot(
            isDeviceSecure = true,
            biometricStatus = BiometricStatus.READY_STRONG,
            isAdmin = true,
            isOwner = true,
            batteryExempt = true,
            serviceRunning = false
        )
        val settings = SecuritySettings(isProtectionEnabled = false)

        val result = ProtectionScoreCalculator.calculate(snapshot, settings)
        assertTrue(result.tier == ProtectionTier.LOW || result.tier == ProtectionTier.CRITICAL)
    }

    @Test
    fun missingScreenLockYieldsCriticalOrLowTier() {
        val snapshot = baseSnapshot(
            isDeviceSecure = false,
            biometricStatus = BiometricStatus.NO_HARDWARE,
            isAdmin = false,
            isOwner = false,
            notifEnabled = false,
            notifPerm = false,
            batteryExempt = false,
            serviceRunning = false
        )
        val settings = SecuritySettings(isProtectionEnabled = false, autoStartOnBoot = false)

        val result = ProtectionScoreCalculator.calculate(snapshot, settings)
        assertEquals(0, result.score)
        assertEquals(ProtectionTier.CRITICAL, result.tier)
    }

    @Test
    fun weakBiometricAwardsLowerPointsThanStrong() {
        val settings = SecuritySettings(isProtectionEnabled = true)
        val strong = ProtectionScoreCalculator.calculate(
            baseSnapshot(biometricStatus = BiometricStatus.READY_STRONG),
            settings
        )
        val weak = ProtectionScoreCalculator.calculate(
            baseSnapshot(biometricStatus = BiometricStatus.READY_WEAK),
            settings
        )
        assertEquals(strong.score - 3, weak.score)
    }
}
