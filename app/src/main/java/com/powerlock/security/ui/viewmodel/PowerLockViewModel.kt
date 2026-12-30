package com.powerlock.security.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.powerlock.security.PowerLockApp
import com.powerlock.security.R
import com.powerlock.security.core.ProtectionScoreCalculator
import com.powerlock.security.core.RiskLevelCalculator
import com.powerlock.security.data.SecurityRepository
import com.powerlock.security.model.AppLanguage
import com.powerlock.security.model.DeviceSecuritySnapshot
import com.powerlock.security.model.DiagnosticCheck
import com.powerlock.security.model.EventCategory
import com.powerlock.security.model.EventSeverity
import com.powerlock.security.model.IntruderPhoto
import com.powerlock.security.model.ProtectionScoreResult
import com.powerlock.security.model.RiskLevel
import com.powerlock.security.model.SecurityEvent
import com.powerlock.security.model.SecuritySettings
import com.powerlock.security.security.IntruderCaptureOutcome
import com.powerlock.security.security.NotificationHelper
import com.powerlock.security.security.PolicyResult
import com.powerlock.security.security.SecurityDiagnosticsRunner
import com.powerlock.security.service.PowerGuardService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PowerLockUiState(
    val settings: SecuritySettings,
    val events: List<SecurityEvent>,
    val photos: List<IntruderPhoto>,
    val snapshot: DeviceSecuritySnapshot,
    val score: ProtectionScoreResult,
    val riskLevel: RiskLevel,
    val diagnostics: List<DiagnosticCheck> = emptyList(),
    val showDiagnosticsDialog: Boolean = false,
    val showDeviceOwnerGuideDialog: Boolean = false,
    val showPasscodeSetupDialog: Boolean = false,
    val deviceOwnerAdbCommand: String = "",
    val isGuardLocked: Boolean = false,
    val isAlarmActive: Boolean = false,
    val alarmRemainingSeconds: Int = 0,
    val lastGuardFeedback: String = "",
    val isCapturingIntruder: Boolean = false
)

class PowerLockViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PowerLockApp
    private val repository = app.repository
    private val inspector = app.inspector
    private val policyManager = app.policyManager
    private val encryptedPhotoStorage = app.encryptedPhotoStorage
    private val intruderDetectionManager = app.intruderDetectionManager

    private val _snapshot = MutableStateFlow(inspector.inspect(repository.isUsingDirectBootStorage))
    private val _diagnostics = MutableStateFlow<List<DiagnosticCheck>>(emptyList())
    private val _showDiagnosticsDialog = MutableStateFlow(false)
    private val _showDeviceOwnerGuideDialog = MutableStateFlow(false)
    private val _showPasscodeSetupDialog = MutableStateFlow(false)
    private val _isGuardLocked = MutableStateFlow(false)
    private val _isAlarmActive = MutableStateFlow(false)
    private val _alarmRemainingSeconds = MutableStateFlow(0)
    private val _lastGuardFeedback = MutableStateFlow("")
    private val _isCapturingIntruder = MutableStateFlow(false)

    private var alarmJob: Job? = null

    private val initialScore = ProtectionScoreCalculator.calculate(
        _snapshot.value,
        repository.settings.value
    )
    private val initialRisk = RiskLevelCalculator.calculate(
        isProtectionEnabled = repository.settings.value.isProtectionEnabled,
        tier = initialScore.tier,
        consecutiveFailedAttempts = repository.settings.value.consecutiveFailedAttempts
    )

    private val _uiState = MutableStateFlow(
        PowerLockUiState(
            settings = repository.settings.value,
            events = repository.events.value,
            photos = repository.photos.value,
            snapshot = _snapshot.value,
            score = initialScore,
            riskLevel = initialRisk,
            deviceOwnerAdbCommand = policyManager.getDeviceOwnerAdbCommand()
        )
    )
    val uiState: StateFlow<PowerLockUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                repository.settings,
                repository.events,
                repository.photos,
                _snapshot,
                PowerGuardService.isRunning
            ) { settings, events, photos, snapshot, isServiceRunning ->
                val syncedSnapshot = snapshot.copy(isGuardServiceRunning = isServiceRunning)
                val score = ProtectionScoreCalculator.calculate(syncedSnapshot, settings)
                val risk = RiskLevelCalculator.calculate(
                    isProtectionEnabled = settings.isProtectionEnabled,
                    tier = score.tier,
                    consecutiveFailedAttempts = settings.consecutiveFailedAttempts
                )
                _uiState.value.copy(
                    settings = settings,
                    events = events,
                    photos = photos,
                    snapshot = syncedSnapshot,
                    score = score,
                    riskLevel = risk,
                    diagnostics = _diagnostics.value,
                    showDiagnosticsDialog = _showDiagnosticsDialog.value,
                    showDeviceOwnerGuideDialog = _showDeviceOwnerGuideDialog.value,
                    showPasscodeSetupDialog = _showPasscodeSetupDialog.value,
                    deviceOwnerAdbCommand = policyManager.getDeviceOwnerAdbCommand(),
                    isGuardLocked = _isGuardLocked.value,
                    isAlarmActive = _isAlarmActive.value,
                    alarmRemainingSeconds = _alarmRemainingSeconds.value,
                    lastGuardFeedback = _lastGuardFeedback.value,
                    isCapturingIntruder = _isCapturingIntruder.value
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun refresh() {
        repository.refreshFromDisk()
        val snap = inspector.inspect(repository.isUsingDirectBootStorage)
        _snapshot.value = snap
        val score = ProtectionScoreCalculator.calculate(snap, repository.settings.value)
        val risk = RiskLevelCalculator.calculate(
            isProtectionEnabled = repository.settings.value.isProtectionEnabled,
            tier = score.tier,
            consecutiveFailedAttempts = repository.settings.value.consecutiveFailedAttempts
        )
        _uiState.value = _uiState.value.copy(
            snapshot = snap,
            score = score,
            riskLevel = risk,
            showDiagnosticsDialog = _showDiagnosticsDialog.value,
            showDeviceOwnerGuideDialog = _showDeviceOwnerGuideDialog.value,
            showPasscodeSetupDialog = _showPasscodeSetupDialog.value,
            isGuardLocked = _isGuardLocked.value,
            isAlarmActive = _isAlarmActive.value,
            alarmRemainingSeconds = _alarmRemainingSeconds.value,
            lastGuardFeedback = _lastGuardFeedback.value,
            isCapturingIntruder = _isCapturingIntruder.value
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
        _isGuardLocked.value = false
        _uiState.value = _uiState.value.copy(isGuardLocked = false)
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

    // --- Active In-App Guard Lock & Intruder Detection AI ---

    fun openGuardScreen() {
        _lastGuardFeedback.value = ""
        _isGuardLocked.value = true
        _uiState.value = _uiState.value.copy(
            isGuardLocked = true,
            lastGuardFeedback = ""
        )
    }

    fun unlockGuardWithDeviceAuth(method: String) {
        alarmJob?.cancel()
        _isAlarmActive.value = false
        _alarmRemainingSeconds.value = 0
        _isGuardLocked.value = false
        _lastGuardFeedback.value = ""
        repository.recordVerificationSuccess(method)
        repository.logEvent(
            category = EventCategory.AUTH,
            severity = EventSeverity.SUCCESS,
            code = SecurityRepository.EventCodes.GUARD_UNLOCK_SUCCESS,
            detail = method
        )
        refresh()
    }

    fun submitGuardPasscode(lifecycleOwner: LifecycleOwner, passcode: String): Boolean {
        if (_isAlarmActive.value) return false
        val settings = repository.settings.value
        if (!settings.hasGuardPasscode) {
            _lastGuardFeedback.value = app.getString(R.string.guard_no_passcode_hint)
            _uiState.value = _uiState.value.copy(lastGuardFeedback = _lastGuardFeedback.value)
            return false
        }

        if (repository.verifyGuardPasscode(passcode)) {
            alarmJob?.cancel()
            _isAlarmActive.value = false
            _alarmRemainingSeconds.value = 0
            _isGuardLocked.value = false
            _lastGuardFeedback.value = ""
            repository.recordVerificationSuccess("GUARD_PASSCODE")
            repository.logEvent(
                category = EventCategory.AUTH,
                severity = EventSeverity.SUCCESS,
                code = SecurityRepository.EventCodes.GUARD_UNLOCK_SUCCESS,
                detail = "GUARD_PASSCODE"
            )
            refresh()
            return true
        }

        // Wrong passcode entered inside the active Guard UI
        val (attempts, eventId) = repository.recordVerificationFailure(
            reason = "Wrong passcode in active Guard screen (attempt #$settings.consecutiveFailedAttempts + 1)".let {
                "Wrong Guard passcode"
            },
            code = SecurityRepository.EventCodes.GUARD_UNLOCK_FAILED
        )

        val feedback = app.getString(R.string.guard_wrong_attempt_msg, attempts)
        _lastGuardFeedback.value = feedback
        _uiState.value = _uiState.value.copy(lastGuardFeedback = feedback)

        if (settings.notifyOnDisable) {
            NotificationHelper.postSecurityAlert(
                context = app,
                title = app.getString(R.string.alert_intruder_attempt_title),
                message = app.getString(R.string.alert_intruder_attempt_message, attempts),
                alertIdOffset = 50 + (attempts % 10)
            )
        }

        // Trigger Intruder Detection AI strictly inside this active foreground Guard session
        if (settings.intruderDetectionEnabled && settings.captureOnFailedAttempt) {
            viewModelScope.launch {
                _isCapturingIntruder.value = true
                _uiState.value = _uiState.value.copy(isCapturingIntruder = true)
                when (val outcome = intruderDetectionManager.captureAndAnalyze(lifecycleOwner, eventId, attempts)) {
                    is IntruderCaptureOutcome.Captured -> {
                        repository.addIntruderPhoto(outcome.photo)
                        repository.linkPhotoToEvent(eventId, outcome.photo.id)
                        val eventCode = if (outcome.photo.faceDetected) {
                            SecurityRepository.EventCodes.INTRUDER_PHOTO_CAPTURED
                        } else {
                            SecurityRepository.EventCodes.INTRUDER_PHOTO_NO_FACE
                        }
                        repository.logEvent(
                            category = EventCategory.ALERT,
                            severity = if (outcome.photo.faceDetected) EventSeverity.CRITICAL else EventSeverity.WARNING,
                            code = eventCode,
                            detail = "attempt=$attempts, faces=${outcome.photo.faceCount}",
                            linkedPhotoId = outcome.photo.id
                        )
                    }
                    is IntruderCaptureOutcome.Skipped -> {
                        repository.logEvent(
                            category = EventCategory.ALERT,
                            severity = EventSeverity.WARNING,
                            code = SecurityRepository.EventCodes.INTRUDER_CAPTURE_SKIPPED,
                            detail = "attempt=$attempts, reason=${outcome.reason}"
                        )
                    }
                }
                _isCapturingIntruder.value = false
                refresh()
            }
        }

        // 3 consecutive failed attempts -> 5-second red flashing alarm overlay
        if (settings.alarmOnThreeAttempts && attempts >= RiskLevelCalculator.ALARM_ATTEMPT_THRESHOLD) {
            triggerFiveSecondAlarm(attempts)
        }

        refresh()
        return false
    }

    private fun triggerFiveSecondAlarm(attempts: Int) {
        alarmJob?.cancel()
        repository.logEvent(
            category = EventCategory.ALERT,
            severity = EventSeverity.CRITICAL,
            code = SecurityRepository.EventCodes.ALARM_TRIGGERED,
            detail = "3-attempt alarm triggered (attempt=$attempts)"
        )
        _isAlarmActive.value = true
        _alarmRemainingSeconds.value = ALARM_DURATION_SECONDS
        _uiState.value = _uiState.value.copy(
            isAlarmActive = true,
            alarmRemainingSeconds = ALARM_DURATION_SECONDS
        )
        alarmJob = viewModelScope.launch {
            for (sec in ALARM_DURATION_SECONDS downTo 1) {
                _alarmRemainingSeconds.value = sec
                _uiState.value = _uiState.value.copy(alarmRemainingSeconds = sec)
                delay(1000L)
            }
            // Hide alarm after exactly 5 seconds; DO NOT clear logs or reset counter.
            _isAlarmActive.value = false
            _alarmRemainingSeconds.value = 0
            _uiState.value = _uiState.value.copy(
                isAlarmActive = false,
                alarmRemainingSeconds = 0
            )
        }
    }

    fun setGuardPasscode(passcode: String): Boolean {
        val ok = repository.setGuardPasscode(passcode)
        if (ok) {
            _showPasscodeSetupDialog.value = false
            refresh()
        }
        return ok
    }

    fun clearGuardPasscode() {
        repository.clearGuardPasscode()
        refresh()
    }

    fun openPasscodeSetupDialog() {
        _showPasscodeSetupDialog.value = true
        _uiState.value = _uiState.value.copy(showPasscodeSetupDialog = true)
    }

    fun dismissPasscodeSetupDialog() {
        _showPasscodeSetupDialog.value = false
        _uiState.value = _uiState.value.copy(showPasscodeSetupDialog = false)
    }

    fun resetFailedAttemptsCounter() {
        repository.updateSettings { it.copy(consecutiveFailedAttempts = 0) }
        refresh()
    }

    // --- Encrypted Intruder Photo Gallery ---

    suspend fun loadDecryptedBitmap(photo: IntruderPhoto): Bitmap? {
        return withContext(Dispatchers.IO) {
            val bytes = encryptedPhotoStorage.decryptToBytes(photo.fileName) ?: return@withContext null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
    }

    fun deleteIntruderPhoto(photoId: String) {
        val removed = repository.deleteIntruderPhoto(photoId) ?: return
        viewModelScope.launch(Dispatchers.IO) {
            encryptedPhotoStorage.deleteFile(removed.fileName)
        }
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.PHOTO_DELETED,
            detail = "photoId=${photoId.take(8)}"
        )
        refresh()
    }

    fun deleteAllIntruderPhotos() {
        val removed = repository.clearAllIntruderPhotos()
        viewModelScope.launch(Dispatchers.IO) {
            encryptedPhotoStorage.deleteAllFiles()
        }
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.WARNING,
            code = SecurityRepository.EventCodes.ALL_PHOTOS_DELETED,
            detail = "count=${removed.size}"
        )
        refresh()
    }

    // --- Standard Biometric / Keyguard Auth Callbacks ---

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
        val (attempts, _) = repository.recordVerificationFailure(reason, code)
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

    // --- Settings ---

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

    fun setIntruderDetectionEnabled(enabled: Boolean) {
        repository.updateSettings { it.copy(intruderDetectionEnabled = enabled) }
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.SETTINGS_CHANGED,
            detail = "intruderDetectionEnabled=$enabled"
        )
    }

    fun setCaptureOnFailedAttempt(enabled: Boolean) {
        repository.updateSettings { it.copy(captureOnFailedAttempt = enabled) }
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.SETTINGS_CHANGED,
            detail = "captureOnFailedAttempt=$enabled"
        )
    }

    fun setAlarmOnThreeAttempts(enabled: Boolean) {
        repository.updateSettings { it.copy(alarmOnThreeAttempts = enabled) }
        repository.logEvent(
            category = EventCategory.SYSTEM,
            severity = EventSeverity.INFO,
            code = SecurityRepository.EventCodes.SETTINGS_CHANGED,
            detail = "alarmOnThreeAttempts=$enabled"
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

    companion object {
        const val ALARM_DURATION_SECONDS = 5
    }
}
