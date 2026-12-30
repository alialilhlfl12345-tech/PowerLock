package com.powerlock.security.security

import android.Manifest
import android.app.KeyguardManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.os.UserManager
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.powerlock.security.admin.PowerLockDeviceAdminReceiver
import com.powerlock.security.model.BiometricStatus
import com.powerlock.security.model.DeviceSecuritySnapshot
import com.powerlock.security.service.PowerGuardService

/**
 * Inspects real Android OS security capabilities using official APIs only.
 */
class DeviceSecurityInspector(private val context: Context) {

    private val appContext = context.applicationContext
    private val keyguardManager =
        appContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    private val devicePolicyManager =
        appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
    private val powerManager =
        appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val userManager =
        appContext.getSystemService(Context.USER_SERVICE) as? UserManager
    private val adminComponent =
        ComponentName(appContext, PowerLockDeviceAdminReceiver::class.java)

    fun getAdminComponent(): ComponentName = adminComponent

    fun inspect(isDirectBootStorageActive: Boolean): DeviceSecuritySnapshot {
        val biometricStatus = detectBiometricStatus()
        val isDeviceSecure = keyguardManager?.isDeviceSecure == true
        val isDeviceLocked = keyguardManager?.isDeviceLocked == true
        val isAdminActive = runCatching {
            devicePolicyManager?.isAdminActive(adminComponent) == true
        }.getOrDefault(false)
        val isDeviceOwner = runCatching {
            devicePolicyManager?.isDeviceOwnerApp(appContext.packageName) == true
        }.getOrDefault(false)

        val notificationsEnabled =
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        val notificationPermissionGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val ignoringBatteryOptimizations = runCatching {
            powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) == true
        }.getOrDefault(false)

        val userRestrictions = runCatching {
            if (isDeviceOwner) {
                devicePolicyManager?.getUserRestrictions(adminComponent)
            } else {
                userManager?.userRestrictions
            }
        }.getOrNull()

        val safeBootBlocked =
            userRestrictions?.getBoolean(UserManager.DISALLOW_SAFE_BOOT, false) == true
        val factoryResetBlocked =
            userRestrictions?.getBoolean(UserManager.DISALLOW_FACTORY_RESET, false) == true

        val cameraPermissionGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val hasFrontCamera = appContext.packageManager
            .hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT)

        return DeviceSecuritySnapshot(
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER?.replaceFirstChar { it.uppercase() } ?: "Android",
            model = Build.MODEL ?: "Device",
            securityPatch = Build.VERSION.SECURITY_PATCH ?: "Unknown",
            isDeviceSecure = isDeviceSecure,
            isDeviceLocked = isDeviceLocked,
            biometricStatus = biometricStatus,
            isDeviceAdminActive = isAdminActive,
            isDeviceOwnerActive = isDeviceOwner,
            areNotificationsEnabled = notificationsEnabled,
            isNotificationPermissionGranted = notificationPermissionGranted,
            isIgnoringBatteryOptimizations = ignoringBatteryOptimizations,
            isGuardServiceRunning = PowerGuardService.isRunning.value,
            isSafeBootBlockedByPolicy = safeBootBlocked,
            isFactoryResetBlockedByPolicy = factoryResetBlocked,
            isDirectBootStorageActive = isDirectBootStorageActive,
            supportsPerAppLocales = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            supportsStrongBiometricWithCredential = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
            isCameraPermissionGranted = cameraPermissionGranted,
            hasFrontCamera = hasFrontCamera
        )
    }

    private fun detectBiometricStatus(): BiometricStatus {
        val biometricManager = BiometricManager.from(appContext)
        val strongResult = biometricManager.canAuthenticate(Authenticators.BIOMETRIC_STRONG)
        if (strongResult == BiometricManager.BIOMETRIC_SUCCESS) {
            return BiometricStatus.READY_STRONG
        }

        val weakResult = biometricManager.canAuthenticate(Authenticators.BIOMETRIC_WEAK)
        return when (weakResult) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.READY_WEAK
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NOT_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricStatus.HW_UNAVAILABLE
            else -> BiometricStatus.UNAVAILABLE
        }
    }
}
