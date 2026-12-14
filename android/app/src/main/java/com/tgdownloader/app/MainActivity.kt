package com.tgdownloader.app

import android.Manifest
import android.app.KeyguardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import com.tgdownloader.app.data.DownloadForegroundService
import com.tgdownloader.app.ui.TgDownloaderApp
import com.tgdownloader.app.ui.AppLockScreen
import com.tgdownloader.app.ui.LocalSecurityController
import com.tgdownloader.app.ui.SecurityUiController
import com.tgdownloader.app.data.DownloadActionBus
import com.tgdownloader.app.ui.theme.AppAccentPreference
import com.tgdownloader.app.ui.theme.AppThemePreference
import com.tgdownloader.app.ui.theme.AppUiStyle
import com.tgdownloader.app.ui.theme.TgDownloaderTheme

class MainActivity : FragmentActivity() {
    private val app get() = application as TgLocalApplication
    private val lock get() = app.appLock
    private lateinit var biometricPrompt: BiometricPrompt
    private val authenticationBusy = mutableStateOf(false)
    private val authenticationMessage = mutableStateOf<String?>(null)
    private val notificationRoute = mutableStateOf<Pair<String, String?>?>(null)
    private var automaticPromptAttempted = false
    private val credentialLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        authenticationBusy.value = false
        if (result.resultCode == RESULT_OK) completeAuthentication()
        else {
            lock.authenticationPurpose = null
            authenticationMessage.value = "未完成验证，可再次使用生物识别或手机锁屏密码。"
        }
    }
    private val sharedText = mutableStateOf<String?>(null)
    private val themePreference = mutableStateOf(AppThemePreference.System)
    private val accentPreference = mutableStateOf(AppAccentPreference.TelegramBlue)
    private val uiStyle = mutableStateOf(AppUiStyle.Current)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* Downloads still run in the foreground service if the user declines. */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        authenticationBusy.value = lock.authenticationPurpose != null
        automaticPromptAttempted = lock.authenticationPurpose != null
        biometricPrompt = BiometricPrompt(this, ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    completeAuthentication()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    authenticationBusy.value = false
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                        authenticate(lock.authenticationPurpose ?: "unlock", credentialOnly = true)
                    } else {
                        lock.authenticationPurpose = null
                        authenticationMessage.value = when (errorCode) {
                            BiometricPrompt.ERROR_LOCKOUT, BiometricPrompt.ERROR_LOCKOUT_PERMANENT ->
                                "生物识别暂时不可用，请使用手机锁屏密码。"
                            BiometricPrompt.ERROR_USER_CANCELED, BiometricPrompt.ERROR_CANCELED ->
                                "已取消验证，点击下方按钮可重新解锁。"
                            else -> errString.toString()
                        }
                    }
                }
                override fun onAuthenticationFailed() {
                    authenticationMessage.value = "未识别成功，请重试或使用手机锁屏密码。"
                }
            })
        themePreference.value = loadThemePreference()
        accentPreference.value = loadAccentPreference()
        uiStyle.value = loadUiStyle()
        if (lock.settings.value.hideRecents || lock.locked.value) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        sharedText.value = if (savedInstanceState?.getBoolean("share_consumed") == true) null else intent.extractSharedText()
        readNotificationIntent(intent)
        setContent {
            TgDownloaderTheme(
                preference = themePreference.value,
                accent = accentPreference.value,
                uiStyle = uiStyle.value,
            ) {
                val settings by lock.settings.collectAsStateWithLifecycle()
                val locked by lock.locked.collectAsStateWithLifecycle()
                val concealed by lock.concealed.collectAsStateWithLifecycle()
                val appStateHolder = rememberSaveableStateHolder()
                LaunchedEffect(settings.hideRecents, locked) {
                    if (settings.hideRecents || locked) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                LaunchedEffect(locked, settings.autoBiometric) {
                    if (locked && settings.autoBiometric && !automaticPromptAttempted) {
                        automaticPromptAttempted = true
                        authenticate("unlock", false)
                    }
                    if (!locked) automaticPromptAttempted = false
                }
                LaunchedEffect(locked, notificationRoute.value) {
                    if (!locked) notificationRoute.value?.let { (command, id) ->
                        app.downloadViewModel
                        DownloadActionBus.dispatch(command, id)
                        notificationRoute.value = null
                        intent.removeExtra("download_command")
                        intent.removeExtra("download_task_id")
                    }
                }
                CompositionLocalProvider(LocalSecurityController provides SecurityUiController(
                    lock, ::authenticate, ::openDeviceSecurity, ::canAuthenticate,
                )) {
                if (locked || concealed) {
                    AppLockScreen(
                        busy = authenticationBusy.value,
                        message = authenticationMessage.value,
                        onUnlock = { authenticate("unlock", false) },
                        onCredential = { authenticate("unlock", true) },
                        onExit = { moveTaskToBack(true) },
                        onManageSecurity = ::openDeviceSecurity,
                    )
                } else {
                appStateHolder.SaveableStateProvider("unlocked-app") {
                TgDownloaderApp(
                    initialSharedText = sharedText.value,
                    themePreference = themePreference.value,
                    onThemePreferenceChange = ::saveThemePreference,
                    accentPreference = accentPreference.value,
                    onAccentPreferenceChange = ::saveAccentPreference,
                    uiStyle = uiStyle.value,
                    onUiStyleChange = ::saveUiStyle,
                    appViewModel = app.downloadViewModel,
                    onSharedTextConsumed = { sharedText.value = null; intent.removeExtra(Intent.EXTRA_TEXT) },
                )
                }
                }
                }
            }
        }
        requestNotificationPermissionIfNeeded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedText.value = intent.extractSharedText()
        readNotificationIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        lock.onForeground()
    }

    override fun onStop() {
        if (!isChangingConfigurations) lock.onBackground()
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("share_consumed", sharedText.value == null)
        super.onSaveInstanceState(outState)
    }

    private fun readNotificationIntent(value: Intent) {
        if (!DownloadActionBus.isTrustedNotification(this, value)) return
        val command = value.getStringExtra("download_command") ?: return
        if (command in setOf("open_completed", "open_failed", "resume_all", "retry", "resume")) {
            notificationRoute.value = command to value.getStringExtra("download_task_id")
        }
    }

    private fun canAuthenticate(): Boolean = getSystemService(KeyguardManager::class.java).isDeviceSecure

    private fun openDeviceSecurity() {
        startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
    }

    @Suppress("DEPRECATION")
    private fun authenticate(purpose: String, credentialOnly: Boolean) {
        if (authenticationBusy.value || isFinishing) return
        if (!canAuthenticate()) {
            authenticationMessage.value = "请先在系统设置中添加锁屏密码或生物识别，再启用应用锁。"
            if (purpose == "enable") openDeviceSecurity()
            return
        }
        lock.authenticationPurpose = purpose
        authenticationMessage.value = null
        authenticationBusy.value = true
        val manager = BiometricManager.from(this)
        val strong = BiometricManager.Authenticators.BIOMETRIC_STRONG
        val weak = BiometricManager.Authenticators.BIOMETRIC_WEAK
        val credential = BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val hasBiometric = manager.canAuthenticate(weak) == BiometricManager.BIOMETRIC_SUCCESS
        if (credentialOnly || !hasBiometric) {
            if (Build.VERSION.SDK_INT >= 30) {
                biometricPrompt.authenticate(BiometricPrompt.PromptInfo.Builder()
                    .setTitle("解锁 TG Local").setSubtitle("使用手机锁屏密码验证身份")
                    .setAllowedAuthenticators(credential).build())
            } else {
                val credentialIntent = getSystemService(KeyguardManager::class.java)
                    .createConfirmDeviceCredentialIntent("验证身份", "使用手机锁屏密码继续 TG Local")
                if (credentialIntent != null) credentialLauncher.launch(credentialIntent)
                else { authenticationBusy.value = false; lock.authenticationPurpose = null }
            }
            return
        }
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(when (purpose) { "enable" -> "开启应用锁"; "disable" -> "关闭应用锁"; else -> "解锁 TG Local" })
            .setSubtitle("使用指纹、人脸或手机锁屏密码验证身份")
        if (Build.VERSION.SDK_INT >= 30) {
            builder.setAllowedAuthenticators(
                (if (manager.canAuthenticate(strong) == BiometricManager.BIOMETRIC_SUCCESS) strong else weak) or credential,
            )
        } else {
            builder.setAllowedAuthenticators(weak).setNegativeButtonText("使用手机密码")
        }
        biometricPrompt.authenticate(builder.build())
    }

    private fun completeAuthentication() {
        val purpose = lock.authenticationPurpose ?: return
        authenticationBusy.value = false
        authenticationMessage.value = null
        lock.authenticated(purpose)
    }

    private fun Intent.extractSharedText(): String? {
        if (action != Intent.ACTION_SEND || type != "text/plain") return null
        return getStringExtra(Intent.EXTRA_TEXT)?.trim()?.takeIf(String::isNotEmpty)
    }

    private fun loadThemePreference(): AppThemePreference {
        val stored = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getString(THEME_PREFERENCE_KEY, null)
        return AppThemePreference.entries.firstOrNull { it.name == stored }
            ?: AppThemePreference.System
    }

    private fun saveThemePreference(preference: AppThemePreference) {
        themePreference.value = preference
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .edit()
            .putString(THEME_PREFERENCE_KEY, preference.name)
            .apply()
    }

    private fun loadAccentPreference(): AppAccentPreference {
        val stored = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getString(ACCENT_PREFERENCE_KEY, null)
        return AppAccentPreference.entries.firstOrNull { it.name == stored }
            ?: AppAccentPreference.TelegramBlue
    }

    private fun saveAccentPreference(preference: AppAccentPreference) {
        accentPreference.value = preference
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .edit()
            .putString(ACCENT_PREFERENCE_KEY, preference.name)
            .apply()
    }

    private fun loadUiStyle(): AppUiStyle {
        val stored = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getString(UI_STYLE_KEY, null)
        return AppUiStyle.entries.firstOrNull { it.name == stored }
            ?: AppUiStyle.Current
    }

    private fun saveUiStyle(style: AppUiStyle) {
        uiStyle.value = style
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .edit()
            .putString(UI_STYLE_KEY, style.name)
            .apply()
    }

    private fun requestNotificationPermissionIfNeeded() {
        DownloadForegroundService.ensureNotificationChannel(this)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "tg_local_preferences"
        const val THEME_PREFERENCE_KEY = "theme_preference"
        const val ACCENT_PREFERENCE_KEY = "accent_preference"
        const val UI_STYLE_KEY = "ui_style"
    }
}
