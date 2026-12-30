package com.powerlock.security

import com.powerlock.security.core.RiskLevelCalculator
import com.powerlock.security.model.ProtectionTier
import com.powerlock.security.model.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class RiskLevelCalculatorTest {

    @Test
    fun consecutiveWrongAttemptsEscalateRiskToCriticalAtThree() {
        assertEquals(RiskLevel.LOW, RiskLevelCalculator.calculate(true, ProtectionTier.HIGH, 0))
        assertEquals(RiskLevel.MEDIUM, RiskLevelCalculator.calculate(true, ProtectionTier.HIGH, 1))
        assertEquals(RiskLevel.HIGH, RiskLevelCalculator.calculate(true, ProtectionTier.HIGH, 2))
        assertEquals(RiskLevel.CRITICAL, RiskLevelCalculator.calculate(true, ProtectionTier.HIGH, 3))
        assertEquals(RiskLevel.CRITICAL, RiskLevelCalculator.calculate(true, ProtectionTier.MAXIMUM, 5))
    }

    @Test
    fun disabledProtectionReportsHighOrCriticalRisk() {
        assertEquals(RiskLevel.HIGH, RiskLevelCalculator.calculate(false, ProtectionTier.LOW, 0))
        assertEquals(RiskLevel.CRITICAL, RiskLevelCalculator.calculate(false, ProtectionTier.CRITICAL, 0))
    }
}
