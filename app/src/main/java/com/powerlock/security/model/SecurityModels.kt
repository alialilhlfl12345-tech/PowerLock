package com.powerlock.security.model

/**
 * Overall protection tier derived strictly from active official Android security controls.
 */
enum class ProtectionTier {
    CRITICAL,
    LOW,
    MEDIUM,
    HIGH,
    MAXIMUM
}

enum class BiometricStatus {
    READY_STRONG,
    READY_WEAK,
    NOT_ENROLLED,
    NO_HARDWARE,
    HW_UNAVAILABLE,
    UNAVAILABLE
}

enum class EventCategory {
    PROTECTION,
    AUTH,
    SYSTEM,
    POLICY,
    ALERT
}

enum class EventSeverity {
    INFO,
    SUCCESS,
    WARNING,
    CRITICAL
}

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            return entries.firstOrNull { it.tag == tag } ?: SYSTEM
        }
    }
}

enum class DiagnosticStatus {
    PASS,
    WARNING,
    FAIL,
    UNSUPPORTED
}

enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

enum class FixAction {
    NONE,
    ENABLE_PROTECTION,
    SETUP_SCREEN_LOCK,
    SETUP_BIOMETRIC,
    ACTIVATE_DEVICE_ADMIN,
    VIEW_DEVICE_OWNER_GUIDE,
    ENABLE_NOTIFICATIONS,
    IGNORE_BATTERY_OPTIMIZATION,
    ENABLE_CAMERA,
    SETUP_GUARD_PASSCODE,
    TEST_AUTH
}

data class NormalizedFaceBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

data class IntruderPhoto(
    val id: String,
    val timestamp: Long,
    val fileName: String,
    val eventId: String,
    val failedAttemptNumber: Int,
    val faceDetected: Boolean,
    val faceCount: Int,
    val faceBox: NormalizedFaceBox? = null,
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val encrypted: Boolean = true
)

data class SecuritySettings(
    val isProtectionEnabled: Boolean = false,
    val autoStartOnBoot: Boolean = true,
    val notifyOnDisable: Boolean = true,
    val lockOnFailedAuth: Boolean = false,
    val failedAuthThreshold: Int = 3,
    val disallowSafeBoot: Boolean = false,
    val disallowFactoryReset: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val lastVerificationTimestamp: Long = 0L,
    val lastVerificationMethod: String = "",
    val consecutiveFailedAttempts: Int = 0,
    val intruderDetectionEnabled: Boolean = true,
    val captureOnFailedAttempt: Boolean = true,
    val alarmOnThreeAttempts: Boolean = true,
    val hasGuardPasscode: Boolean = false
)

data class SecurityEvent(
    val id: String,
    val timestamp: Long,
    val category: EventCategory,
    val severity: EventSeverity,
    val code: String,
    val detail: String = "",
    val linkedPhotoId: String = ""
)

data class DeviceSecuritySnapshot(
    val androidRelease: String,
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val securityPatch: String,
    val isDeviceSecure: Boolean,
    val isDeviceLocked: Boolean,
    val biometricStatus: BiometricStatus,
    val isDeviceAdminActive: Boolean,
    val isDeviceOwnerActive: Boolean,
    val areNotificationsEnabled: Boolean,
    val isNotificationPermissionGranted: Boolean,
    val isIgnoringBatteryOptimizations: Boolean,
    val isGuardServiceRunning: Boolean,
    val isSafeBootBlockedByPolicy: Boolean,
    val isFactoryResetBlockedByPolicy: Boolean,
    val isDirectBootStorageActive: Boolean,
    val supportsPerAppLocales: Boolean,
    val supportsStrongBiometricWithCredential: Boolean,
    val isCameraPermissionGranted: Boolean = false,
    val hasFrontCamera: Boolean = false
) {
    val canAuthenticate: Boolean
        get() = isDeviceSecure ||
            biometricStatus == BiometricStatus.READY_STRONG ||
            biometricStatus == BiometricStatus.READY_WEAK
}

data class ProtectionScoreResult(
    val score: Int,
    val maxScore: Int,
    val tier: ProtectionTier,
    val activeControlsCount: Int,
    val totalControlsCount: Int
)

data class DiagnosticCheck(
    val id: String,
    val titleResKey: String,
    val status: DiagnosticStatus,
    val detailResKey: String,
    val fixAction: FixAction = FixAction.NONE
)
