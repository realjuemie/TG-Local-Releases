package com.tgdownloader.app.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import com.tgdownloader.app.TgLocalApplication
import java.util.UUID
import java.security.MessageDigest

/** Only the private receiver and application UI may dispatch these controls. */
object DownloadActionBus {
    private const val EXTRA_CAPABILITY = "tg_local_notification_capability"
    @Synchronized private fun capability(context: Context): String {
        val prefs = context.getSharedPreferences("notification_routing", Context.MODE_PRIVATE)
        return prefs.getString("capability", null) ?: UUID.randomUUID().toString().also {
            prefs.edit().putString("capability", it).commit()
        }
    }
    fun signNotificationIntent(context: Context, intent: Intent) {
        intent.putExtra(EXTRA_CAPABILITY, capability(context))
    }
    fun isTrustedNotification(context: Context, intent: Intent): Boolean {
        val supplied = intent.getStringExtra(EXTRA_CAPABILITY) ?: return false
        return MessageDigest.isEqual(supplied.toByteArray(), capability(context).toByteArray())
    }
    @Volatile var handler: ((String, String?) -> Unit)? = null
    fun dispatch(command: String, taskId: String? = null) {
        if (Looper.myLooper() == Looper.getMainLooper()) handler?.invoke(command, taskId)
        else Handler(Looper.getMainLooper()).post { handler?.invoke(command, taskId) }
    }
}

class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val command = intent.getStringExtra("command") ?: return
        if (command !in setOf("pause_all", "cancel_all", "pause", "cancel")) return
        (context.applicationContext as? TgLocalApplication)?.downloadViewModel
        DownloadActionBus.dispatch(command, intent.getStringExtra("task_id"))
        if (command == "pause_all") DownloadForegroundService.showPaused(context)
    }
}
