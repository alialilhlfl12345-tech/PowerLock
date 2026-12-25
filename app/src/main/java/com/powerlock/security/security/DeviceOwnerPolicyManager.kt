package com.powerlock.security.security

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.powerlock.security.admin.PowerLockDeviceAdminReceiver

sealed interface PolicyResult {
    data object Success : PolicyResult
    data class Failure(val reason: String) : PolicyResult
}

/**
 * Safe wrapper for official Device Admin and Device Owner APIs.
 * Every privileged call checks authorization first and catches SecurityException.
 */
class DeviceOwnerPolicyManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val dpm = appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
    private val adminComponent = ComponentName(appContext, PowerLockDeviceAdminReceiver::class.java)

    val isAdminActive: Boolean
        get() = runCatching { dpm?.isAdminActive(adminComponent) == true }.getOrDefault(false)

    val isDeviceOwner: Boolean
        get() = runCatching { dpm?.isDeviceOwnerApp(appContext.packageName) == true }.getOrDefault(false)

    fun buildDeviceAdminActivationIntent(explanation: String): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, explanation)
        }
    }

    fun getDeviceOwnerAdbCommand(): String {
        return "adb shell dpm set-device-owner ${appContext.packageName}/${PowerLockDeviceAdminReceiver::class.java.name}"
    }

    /**
     * Immediately locks the device screen using official DevicePolicyManager.lockNow().
     * Requires active Device Admin.
     */
    fun lockDeviceNow(): PolicyResult {
        val manager = dpm ?: return PolicyResult.Failure("DevicePolicyManager unavailable")
        if (!isAdminActive) return PolicyResult.Failure("Device Admin is not active")
        return try {
            manager.lockNow()
            PolicyResult.Success
        } catch (e: SecurityException) {
            PolicyResult.Failure(e.message ?: "Permission denied")
        }
    }

    /**
     * Safely removes Device Admin (typically invoked after user authenticates inside PowerLock).
     */
    fun removeDeviceAdmin(): PolicyResult {
        val manager = dpm ?: return PolicyResult.Failure("DevicePolicyManager unavailable")
        if (!isAdminActive) return PolicyResult.Success
        return try {
            manager.removeActiveAdmin(adminComponent)
            PolicyResult.Success
        } catch (e: SecurityException) {
            PolicyResult.Failure(e.message ?: "Cannot remove Device Admin")
        }
    }

    /**
     * Applies or clears UserManager.DISALLOW_SAFE_BOOT.
     * Official Android API — available ONLY when PowerLock is provisioned as Device Owner.
     */
    fun setDisallowSafeBoot(disallow: Boolean): PolicyResult {
        return applyUserRestriction(UserManager.DISALLOW_SAFE_BOOT, disallow)
    }

    /**
     * Applies or clears UserManager.DISALLOW_FACTORY_RESET.
     * Official Android API — available ONLY when PowerLock is provisioned as Device Owner.
     */
    fun setDisallowFactoryReset(disallow: Boolean): PolicyResult {
        return applyUserRestriction(UserManager.DISALLOW_FACTORY_RESET, disallow)
    }

    private fun applyUserRestriction(restriction: String, enabled: Boolean): PolicyResult {
        val manager = dpm ?: return PolicyResult.Failure("DevicePolicyManager unavailable")
        if (!isDeviceOwner) {
            return PolicyResult.Failure("Requires Device Owner mode")
        }
        return try {
            if (enabled) {
                manager.addUserRestriction(adminComponent, restriction)
            } else {
                manager.clearUserRestriction(adminComponent, restriction)
            }
            PolicyResult.Success
        } catch (e: SecurityException) {
            PolicyResult.Failure(e.message ?: "Policy rejected by OS")
        } catch (e: IllegalArgumentException) {
            PolicyResult.Failure(e.message ?: "Unsupported restriction")
        }
    }
}
