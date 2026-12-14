package com.tgdownloader.app

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.tgdownloader.app.security.AppLockManager
import com.tgdownloader.app.ui.AppViewModel

/** One task owner per process: closing an Activity must not orphan its downloads. */
class TgLocalApplication : Application(), ViewModelStoreOwner {
    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(this, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_SCREEN_OFF) appLock.lockNow()
            }
        }, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
    }
    override val viewModelStore = ViewModelStore()
    val appLock by lazy { AppLockManager(this) }
    val downloadViewModel: AppViewModel by lazy {
        ViewModelProvider(this, ViewModelProvider.AndroidViewModelFactory.getInstance(this))
            .get(AppViewModel::class.java)
    }
}
