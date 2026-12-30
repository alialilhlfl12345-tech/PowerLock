package com.powerlock.security.core

import com.powerlock.security.model.ProtectionTier
import com.powerlock.security.model.RiskLevel

/**
 * Pure deterministic risk-level calculator combining protection posture
 * with consecutive unauthorized access attempts.
 */
object RiskLevelCalculator {

    const val ALARM_ATTEMPT_THRESHOLD = 3

    fun calculate(
        isProtectionEnabled: Boolean,
        tier: ProtectionTier,
        consecutiveFailedAttempts: Int
    ): RiskLevel {
        return when {
            consecutiveFailedAttempts >= ALARM_ATTEMPT_THRESHOLD -> RiskLevel.CRITICAL
            consecutiveFailedAttempts == 2 -> RiskLevel.HIGH
            !isProtectionEnabled && tier == ProtectionTier.CRITICAL -> RiskLevel.CRITICAL
            !isProtectionEnabled -> RiskLevel.HIGH
            consecutiveFailedAttempts == 1 -> RiskLevel.MEDIUM
            tier == ProtectionTier.LOW || tier == ProtectionTier.CRITICAL -> RiskLevel.HIGH
            tier == ProtectionTier.MEDIUM -> RiskLevel.MEDIUM
            else -> RiskLevel.LOW
        }
    }
}
