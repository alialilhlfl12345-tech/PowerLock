package com.powerlock.security.security

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

sealed interface AuthOutcome {
    data class Success(val method: String) : AuthOutcome
    data class Failed(val reason: String, val isLockout: Boolean = false) : AuthOutcome
    data class Cancelled(val reason: String) : AuthOutcome
    data object NoDeviceLockConfigured : AuthOutcome
}

/**
 * Official Android BiometricPrompt + Keyguard authentication handler.
 * Handles Android 10 (API 29) and Android 11+ (API 30+) differences safely.
 * Never reads or stores the user's PIN, Pattern, Password, or biometric templates.
 */
object AuthManager {

    const val METHOD_BIOMETRIC = "BIOMETRIC"
    const val METHOD_DEVICE_CREDENTIAL = "DEVICE_CREDENTIAL"
    const val METHOD_VERIFIED = "DEVICE_AUTH"

    fun canAuthenticate(context: Context): Boolean {
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (keyguardManager?.isDeviceSecure == true) return true
        val bm = BiometricManager.from(context)
        return bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }

    @Suppress("DEPRECATION")
    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        description: String,
        onResult: (AuthOutcome) -> Unit
    ) {
        if (!canAuthenticate(activity)) {
            onResult(AuthOutcome.NoDeviceLockConfigured)
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                val method = when (result.authenticationType) {
                    BiometricPrompt.AUTHENTICATION_RESULT_TYPE_BIOMETRIC -> METHOD_BIOMETRIC
                    BiometricPrompt.AUTHENTICATION_RESULT_TYPE_DEVICE_CREDENTIAL -> METHOD_DEVICE_CREDENTIAL
                    else -> METHOD_VERIFIED
                }
                onResult(AuthOutcome.Success(method))
            }

            override fun onAuthenticationFailed() {
                // Single bad biometric touch / attempt; dialog stays open for retry.
                // We still notify caller via a separate failed callback if desired,
                // or track terminal failures in onAuthenticationError.
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                val message = errString.toString().ifBlank { "Error $errorCode" }
                when (errorCode) {
                    BiometricPrompt.ERROR_USER_CANCELED,
                    BiometricPrompt.ERROR_CANCELED,
                    BiometricPrompt.ERROR_NEGATIVE_BUTTON -> {
                        onResult(AuthOutcome.Cancelled(message))
                    }
                    BiometricPrompt.ERROR_LOCKOUT,
                    BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> {
                        onResult(AuthOutcome.Failed(message, isLockout = true))
                    }
                    BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL -> {
                        onResult(AuthOutcome.NoDeviceLockConfigured)
                    }
                    else -> {
                        onResult(AuthOutcome.Failed(message, isLockout = false))
                    }
                }
            }
        }

        val prompt = BiometricPrompt(activity, executor, callback)
        val promptInfoBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setDescription(description)
            .setConfirmationRequired(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            promptInfoBuilder.setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
        } else {
            // API 29 (Android 10): BIOMETRIC_STRONG | DEVICE_CREDENTIAL is unsupported.
            promptInfoBuilder.setDeviceCredentialAllowed(true)
        }

        try {
            prompt.authenticate(promptInfoBuilder.build())
        } catch (e: IllegalArgumentException) {
            onResult(AuthOutcome.Failed(e.message ?: "Authentication prompt configuration error"))
        } catch (e: IllegalStateException) {
            onResult(AuthOutcome.Failed(e.message ?: "Authentication unavailable"))
        }
    }
}
