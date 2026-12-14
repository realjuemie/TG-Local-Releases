package com.tgdownloader.app.security

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PrivacyPreferences(
    val lockEnabled: Boolean = false,
    val autoBiometric: Boolean = true,
    val lockAfterSeconds: Int = 0,
    val hideRecents: Boolean = false,
    val hideNotificationNames: Boolean = false,
    val lowPowerEffects: Boolean = false,
)

/** UI privacy gate only. Exported media remains accessible in its chosen folder. */
class AppLockManager(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readPreferences(context))
    val settings = _settings.asStateFlow()
    private val _locked = MutableStateFlow(_settings.value.lockEnabled)
    val locked = _locked.asStateFlow()
    private val _concealed = MutableStateFlow(false)
    val concealed = _concealed.asStateFlow()
    private var backgroundAt: Long? = null
    private var authenticated = false
    // Kept only in memory so configuration changes can deliver a system prompt result.
    var authenticationPurpose: String? = null

    fun onForeground() {
        val value = _settings.value
        if (value.lockEnabled && LockPolicy.requiresLock(
                authenticated, backgroundAt, SystemClock.elapsedRealtime(), value.lockAfterSeconds,
            )) _locked.value = true
        backgroundAt = null
        _concealed.value = false
    }

    fun onBackground() {
        backgroundAt = SystemClock.elapsedRealtime()
        if (_settings.value.lockEnabled) {
            _concealed.value = true
            if (_settings.value.lockAfterSeconds == 0) _locked.value = true
        }
    }

    fun lockNow() {
        if (_settings.value.lockEnabled) {
            authenticated = false
            _locked.value = true
        }
    }

    /** Only called after the platform reports successful authentication. */
    fun authenticated(purpose: String) {
        authenticated = true
        _locked.value = false
        _concealed.value = false
        backgroundAt = null
        authenticationPurpose = null
        when (purpose) {
            "enable" -> save(_settings.value.copy(lockEnabled = true, hideRecents = true, hideNotificationNames = true))
            "disable" -> save(_settings.value.copy(lockEnabled = false))
        }
    }

    fun updateOptions(value: PrivacyPreferences) {
        // The settings UI cannot bypass authentication by directly changing this flag.
        save(value.copy(lockEnabled = _settings.value.lockEnabled))
    }

    private fun save(value: PrivacyPreferences) {
        preferences.edit()
            .putBoolean("lock_enabled", value.lockEnabled)
            .putBoolean("auto_biometric", value.autoBiometric)
            .putInt("lock_seconds", value.lockAfterSeconds.coerceIn(0, 300))
            .putBoolean("hide_recents", value.hideRecents)
            .putBoolean("hide_notification_names", value.hideNotificationNames)
            .putBoolean("low_power_effects", value.lowPowerEffects)
            .apply()
        _settings.value = value
    }

    companion object {
        private const val PREFS = "tg_local_privacy"
        fun readPreferences(context: Context): PrivacyPreferences {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return PrivacyPreferences(
                lockEnabled = prefs.getBoolean("lock_enabled", false),
                autoBiometric = prefs.getBoolean("auto_biometric", true),
                lockAfterSeconds = prefs.getInt("lock_seconds", 0).coerceIn(0, 300),
                hideRecents = prefs.getBoolean("hide_recents", false),
                hideNotificationNames = prefs.getBoolean("hide_notification_names", false),
                lowPowerEffects = prefs.getBoolean("low_power_effects", false),
            )
        }
    }
}

internal object LockPolicy {
    fun requiresLock(authenticated: Boolean, backgroundAt: Long?, now: Long, delaySeconds: Int): Boolean =
        !authenticated || (backgroundAt != null &&
            (now < backgroundAt || now - backgroundAt >= delaySeconds.coerceAtLeast(0) * 1_000L))
}
