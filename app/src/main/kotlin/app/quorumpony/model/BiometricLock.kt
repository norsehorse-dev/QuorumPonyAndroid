// SPDX-License-Identifier: Apache-2.0
//
//  BiometricLock.kt — gates the app behind device authentication (biometric,
//  falling back to the device PIN/pattern/password), ported from the iOS
//  BiometricLock. If the device has no lock configured, the app opens rather
//  than trapping the user out of their own backups.
//
package app.quorumpony.model

import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat

object BiometricLock {

    private const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    /** True when the device can show some form of credential prompt. */
    fun canAuthenticate(activity: AppCompatActivity): Boolean =
        BiometricManager.from(activity)
            .canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

    /**
     * Shows the system credential prompt. If no credential is configured at
     * all, reports success immediately (don't lock the user out).
     */
    fun authenticate(
        activity: AppCompatActivity,
        title: String,
        subtitle: String,
        onResult: (Boolean) -> Unit,
    ) {
        if (!canAuthenticate(activity)) {
            onResult(true)
            return
        }
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onResult(true)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onResult(false)
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(AUTHENTICATORS)
            .build()
        prompt.authenticate(info)
    }
}
