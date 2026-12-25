package com.powerlock.security.core

import com.powerlock.security.model.BiometricStatus
import com.powerlock.security.model.DeviceSecuritySnapshot
import com.powerlock.security.model.ProtectionScoreResult
import com.powerlock.security.model.ProtectionTier
import com.powerlock.security.model.SecuritySettings

/**
 * Pure deterministic calculator that evaluates real active OS protections.
 * Never inflates the score for unavailable or simulated capabilities.
 */
object ProtectionScoreCalculator {

    const val MAX_SCORE = 100

    fun calculate(
        snapshot: DeviceSecuritySnapshot,
        settings: SecuritySettings
    ): ProtectionScoreResult {
        var score = 0
        var activeCount = 0
        val totalControls = 8

        // 1. PowerLock protection mode enabled (20 pts)
        if (settings.isProtectionEnabled) {
            score += 20
            activeCount++
        }

        // 2. Native device screen lock configured (PIN / Pattern / Password) (15 pts)
        if (snapshot.isDeviceSecure) {
            score += 15
            activeCount++
        }

        // 3. Biometric prompt ready (10 pts for strong, 7 pts for weak)
        when (snapshot.biometricStatus) {
            BiometricStatus.READY_STRONG -> {
                score += 10
                activeCount++
            }
            BiometricStatus.READY_WEAK -> {
                score += 7
                activeCount++
            }
            else -> Unit
        }

        // 4. Device Admin active (15 pts)
        if (snapshot.isDeviceAdminActive) {
            score += 15
            activeCount++
        }

        // 5. Device Owner active (15 pts) - unlocks official safe-boot / factory-reset restrictions
        if (snapshot.isDeviceOwnerActive) {
            score += 15
            activeCount++
        }

        // 6. Foreground Guard Service running (10 pts)
        if (snapshot.isGuardServiceRunning) {
            score += 10
            activeCount++
        }

        // 7. Alert notifications available & enabled (8 pts)
        if (snapshot.areNotificationsEnabled && snapshot.isNotificationPermissionGranted && settings.notifyOnDisable) {
            score += 8
            activeCount++
        }

        // 8. Auto-start on boot + battery optimization exemption (7 pts split)
        var resiliencePoints = 0
        if (settings.autoStartOnBoot) resiliencePoints += 4
        if (snapshot.isIgnoringBatteryOptimizations) resiliencePoints += 3
        score += resiliencePoints
        if (settings.autoStartOnBoot && snapshot.isIgnoringBatteryOptimizations) {
            activeCount++
        }

        val clamped = score.coerceIn(0, MAX_SCORE)

        val tier = when {
            !settings.isProtectionEnabled || !snapshot.isDeviceSecure -> {
                if (clamped >= 30) ProtectionTier.LOW else ProtectionTier.CRITICAL
            }
            clamped >= 88 && snapshot.isDeviceOwnerActive -> ProtectionTier.MAXIMUM
            clamped >= 68 -> ProtectionTier.HIGH
            clamped >= 45 -> ProtectionTier.MEDIUM
            clamped >= 25 -> ProtectionTier.LOW
            else -> ProtectionTier.CRITICAL
        }

        return ProtectionScoreResult(
            score = clamped,
            maxScore = MAX_SCORE,
            tier = tier,
            activeControlsCount = activeCount,
            totalControlsCount = totalControls
        )
    }
}
