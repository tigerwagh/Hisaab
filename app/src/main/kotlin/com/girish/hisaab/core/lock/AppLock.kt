package com.girish.hisaab.core.lock

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.fragment.app.FragmentActivity
import com.girish.hisaab.R
import com.girish.hisaab.domain.time.AppClock
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Optional fingerprint or screen lock when opening the app (SPEC FR-U10). */
@Singleton
class AppLock @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val clock: AppClock,
) {
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()
    private var leftAt: Instant? = null

    /** Without a screen lock on the phone there is nothing to ask for, so the app stays open. */
    fun isAvailable(): Boolean = context.getSystemService<KeyguardManager>()?.isDeviceSecure == true

    fun onLeave() {
        leftAt = clock.now()
    }

    /** Switching away for a moment, e.g. to copy something, doesn't lock the app. */
    fun onReturn() {
        val left = leftAt ?: return
        if (Duration.between(left, clock.now()) > GRACE) _isUnlocked.value = false
    }

    /** Called when I turn the lock on, so it doesn't close on me right away. */
    fun markUnlocked() {
        _isUnlocked.value = true
    }

    fun ask(activity: FragmentActivity) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = markUnlocked()
        }
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.lock_title))
            .setAllowedAuthenticators(BIOMETRIC_WEAK or DEVICE_CREDENTIAL)
            .build()
        BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback).authenticate(info)
    }

    private companion object {
        val GRACE: Duration = Duration.ofSeconds(30)
    }
}
