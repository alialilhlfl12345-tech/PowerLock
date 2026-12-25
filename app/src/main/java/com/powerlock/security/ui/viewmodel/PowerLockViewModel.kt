package com.powerlock.security.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.powerlock.security.PowerLockApp
import com.powerlock.security.R
import com.powerlock.security.core.ProtectionScoreCalculator
import com.powerlock.security.data.SecurityRepository
import com.powerlock.security.model.AppLanguage
import com.powerlock.security.model.DeviceSecuritySnapshot
import com.powerlock.security.model.DiagnosticCheck
import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.model.ProtectionScoreResult
import com.powerlock.security.model.SecurityEvent
import com.powerlock.security.model.SecuritySettings
import com.powerlock.security.security.NotificationHelper
import com.powerlock.security.security.PolicyResult
import com.powerlock.security.security.SecurityDiagnosticsRunner
import com.powerlock.security.service.PowerGuardService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class PowerLockUiState(
    val settings: SecuritySettings,
    val events: List<SecurityEvent>,
    val snapshot: DeviceSecuritySnapshot,
    val score: ProtectionScoreResult,
    val diagnostics: List<DiagnosticCheck> = emptyList(),
    val showDiagnosticsDialog: Boolean = false,
    val showDeviceOwnerGuideDialog: Boolean = false,
    val deviceOwnerAdbCommand: String = ""
)

class PowerLockViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PowerLockApp
    private val repository = app.repository
    private val inspector = app.inspector
    private val policyManager = app.policyManager

    private val _snapshot = MutableStateFlow(inspector.inspect(repository.isUsingDirectBootStorage))
    private val _diagnostics = MutableStateFlow<List<DiagnosticCheck>>(emptyList())
    private val _showDiagnosticsDialog = MutableStateFlow(false)
    private val _showDeviceOwnerGuideDialog = MutableStateFlow(false)

    private val initialScore = ProtectionScoreCalculator.calculate(
        _snapshot.value,
        repository.settings.value
    )

    private val _uiState = MutableStateFlow(
        PowerLockUiState(
            settings = repository.settings.value,
            events = repository.events.value,
            snapshot = _snapshot.value,
            score = initialScore,
            deviceOwnerAdbCommand = policyManager.getDeviceOwnerAdbCommand()
        )
    )
    val uiState: StateFlow<PowerLockUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.settings,
                repository.events,
                _snapshot,
                PowerGuardService.isRunning,
                _diagnostics
            ) { settings, events, snapshot, isServiceRunning, diagnostics ->
                val syncedSnapshot = snapshot.copy(isGuardServiceRunning = isServiceRunning)
                val score = ProtectionScoreCalculator.calculate(syncedSnapshot, settings)
                _uiState.value.copy(
                    settings = settings,
                    events = events,
                    snapshot = syncedSnapshot,
                    score = score,
                    diagnostics = diagnostics,
                    showDiagnosticsDialog = _showDiagnosticsDialog.value,
                    showDeviceOwnerGuideDialog = _showDeviceOwnerGuideDialog.value,
                    deviceOwnerAdbCommand = policyManager.getDeviceOwnerAdbCommand()
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun refresh() {
        repository.refreshFromDisk()
        _snapshot.value = inspector.inspect(repository.isUsingDirectBootStorage)
        _uiState.value = _uiState.value.copy(
            showDiagnosticsDialog = _showDiagnosticsDialog.value,
            showDeviceOwnerGuideDialog = _showDeviceOwnerGuideDialog.value
        )
    }

    fun enableProtection(): Boolean {
        repository.updateSettings { it.copy(isProtectionEnabled = true) }
        val serviceStarted = PowerGuardService.start(app)
        repository.logEvent(
            category = EventCategory.PROTECTION,
            severity = EventSeverity.SUCCESS,
            code = SecurityRepository.EventCodes.PROTECTION_ENABLED,
            detail = if (serviceStarted) "Guard service started" else "Protection enabled (service blocked by OS)"
        )
        refresh()
        return serviceStarted
    }

    /**
     * Call ONLY after official BiometricPrompt / Keyguard authentication succeeds.
     */
    fun disableProtection() {
        repository.updateSettings { it.copy(isProtectionEnabled = false) }
        PowerGuardService.stop(app)
        repository.logEvent(
            category = EventCategory.PROTECTION,
            severity = EventSeverity.WARNING,
            code = SecurityRepository.EventCodes.PROTECTION_DISABLED,
            detail = "Disabled after verified device authentication"
        )
        if (repository.settings.value.notifyOnDisable) {
            NotificationHelper.postSecurityAlert(
                context = app,
                title = app.getString(R.string.alert_protection_disabled_title),
                message = app.getString(R.string.alert_protection_disabled_message),
                alertIdOffset = 10
            )
        }
        refresh()
    }

    fun onAuthSuccess(method: String) {
        repository.recordVerificationSuccess(method)
        refresh()
    }

    fun onAuthFailure(reason: String, isLockout: Boolean): Boolean {
        val code = if (isLockout) {
            SecurityRepository.EventCodes.AUTH_LOCKOUT
        } else {
            SecurityRepository.EventCodes.AUTH_FAILED
        }
        val attempts = repository.recordVerificationFailure(reason, code)
        val settings = repository.settings.value
        var lockedNow = false

        if (settings.notifyOnDisable && attempts >= 2) {
            NotificationHelper.postSecurityAlert(
                context = app,
                title = app.getString(R.string.alert_unauthorized_attempt_title),
                message = app.getString(R.string.alert_unauthorized_attempt_message, attempts),
                alertIdOffset = 15
            )
        }

        if (settings.lockOnFailedAuth && policyManager.isAdminActive && attempts >= settings.failedAuthThreshold) {
            val lockResult = policyManager.lockDeviceNow()
            if (lockResult is PolicyResult.Success) {
                lockedNow = true
                repository.logEvent(
                    category = EventCategory.ALERT,
                    severity = EventSeverity.CRITICAL,
                    code = SecurityRepository.EventCodes.FAILED_AUTH_AUTO_LOCK,
                    detail = "Locked after $attempts failed attempts"
                )
            }
        }
        refresh()
        return lockedNow
    }

    fun onAuthCancelled(reason: String) {
        repository.logEvent(
            category = EventCategory.AUTH,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.AUTH_CANCELLED,
            detail = reason
        )
    }

    fun setAutoStartOnBoot(enabled: Boolean) {
        repository.updateSettings { it.copy(autoStartOnBoot = enabled) }
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.SETTINGS_CHANGED,
            detail = "autoStartOnBoot=$enabled"
        )
    }

    fun setNotifyOnDisable(enabled: Boolean) {
        repository.updateSettings { it.copy(notifyOnDisable = enabled) }
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.SETTINGS_CHANGED,
            detail = "notifyOnDisable=$enabled"
        )
    }

    fun setLockOnFailedAuth(enabled: Boolean) {
        repository.updateSettings { it.copy(lockOnFailedAuth = enabled) }
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.SETTINGS_CHANGED,
            detail = "lockOnFailedAuth=$enabled"
        )
    }

    fun setFailedAuthThreshold(threshold: Int) {
        val clamped = threshold.coerceIn(2, 10)
        repository.updateSettings { it.copy(failedAuthThreshold = clamped) }
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.SETTINGS_CHANGED,
            detail = "failedAuthThreshold=$clamped"
        )
    }

    fun setDisallowSafeBoot(disallow: Boolean): PolicyResult {
        val result = policyManager.setDisallowSafeBoot(disallow)
        if (result is PolicyResult.Success) {
            repository.updateSettings { it.copy(disallowSafeBoot = disallow) }
            repository.logEvent(
                category = EventCategory.POLICY,
                severity = EventSeverity.SUCCESS,
                code = SecurityRepository.EventCodes.DEVICE_OWNER_POLICY_UPDATED,
                detail = "DISALLOW_SAFE_BOOT=$disallow"
            )
        } else if (result is PolicyResult.Failure) {
            repository.logEvent(
                category = EventCategory.ALERT,
                severity = EventSeverity.WARNING,
                code = SecurityRepository.EventCodes.DEVICE_OWNER_POLICY_ERROR,
                detail = "DISALLOW_SAFE_BOOT: ${result.reason}"
            )
        }
        refresh()
        return result
    }

    fun setDisallowFactoryReset(disallow: Boolean): PolicyResult {
        val result = policyManager.setDisallowFactoryReset(disallow)
        if (result is PolicyResult.Success) {
            repository.updateSettings { it.copy(disallowFactoryReset = disallow) }
            repository.logEvent(
                category = EventCategory.POLICY,
                severity = EventSeverity.SUCCESS,
                code = SecurityRepository.EventCodes.DEVICE_OWNER_POLICY_UPDATED,
                detail = "DISALLOW_FACTORY_RESET=$disallow"
            )
        } else if (result is PolicyResult.Failure) {
            repository.logEvent(
                category = EventCategory.ALERT,
                severity = EventSeverity.WARNING,
                code = SecurityRepository.EventCodes.DEVICE_OWNER_POLICY_ERROR,
                detail = "DISALLOW_FACTORY_RESET: ${result.reason}"
            )
        }
        refresh()
        return result
    }

    fun setAppLanguage(language: AppLanguage) {
        repository.updateSettings { it.copy(appLanguage = language) }
        PowerLockApp.applyLanguage(language)
    }

    fun emergencyLockNow(): PolicyResult {
        val result = policyManager.lockDeviceNow()
        if (result is PolicyResult.Success) {
            repository.logEvent(
                category = EventCategory.PROTECTION,
                severity = EventSeverity.WARNING,
                code = SecurityRepository.EventCodes.EMERGENCY_LOCK,
                detail = "User triggered immediate DevicePolicyManager.lockNow()"
            )
        }
        refresh()
        return result
    }

    fun removeDeviceAdmin(): PolicyResult {
        val result = policyManager.removeDeviceAdmin()
        refresh()
        return result
    }

    fun clearEventLog() {
        repository.clearEvents()
    }

    fun runDiagnostics() {
        val freshSnapshot = inspector.inspect(repository.isUsingDirectBootStorage)
        _snapshot.value = freshSnapshot
        val results = SecurityDiagnosticsRunner.run(freshSnapshot, repository.settings.value)
        _diagnostics.value = results
        _showDiagnosticsDialog.value = true
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.DIAGNOSTIC_RUN,
            detail = "checks=${results.size}"
        )
        _uiState.value = _uiState.value.copy(
            snapshot = freshSnapshot,
            diagnostics = results,
            showDiagnosticsDialog = true
        )
    }

    fun dismissDiagnosticsDialog() {
        _showDiagnosticsDialog.value = false
        _uiState.value = _uiState.value.copy(showDiagnosticsDialog = false)
    }

    fun openDeviceOwnerGuide() {
        _showDeviceOwnerGuideDialog.value = true
        _uiState.value = _uiState.value.copy(showDeviceOwnerGuideDialog = true)
    }

    fun dismissDeviceOwnerGuide() {
        _showDeviceOwnerGuideDialog.value = false
        _uiState.value = _uiState.value.copy(showDeviceOwnerGuideDialog = false)
    }

    fun buildDeviceAdminIntent() =
        policyManager.buildDeviceAdminActivationIntent(app.getString(R.string.device_admin_prompt_explanation))
}
