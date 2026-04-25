package com.gesturelauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val storage = GestureStorageManager(context)
            if (storage.isServiceOn()) {
                val svc = Intent(context, GestureOverlayService::class.java)
                context.startForegroundService(svc)
            }
        }
    }
}
