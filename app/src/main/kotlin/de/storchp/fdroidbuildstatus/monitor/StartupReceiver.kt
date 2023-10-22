package de.storchp.fdroidbuildstatus.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class StartupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Intent.ACTION_BOOT_COMPLETED == intent.action) {
            MonitorJobService.schedule(context)
        } else {
            Log.d(TAG, "received unsupported Intent $intent")
        }
    }

    companion object {
        private const val TAG = "StartupReceiver"
    }
}