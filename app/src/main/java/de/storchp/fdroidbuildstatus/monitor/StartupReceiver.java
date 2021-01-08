package de.storchp.fdroidbuildstatus.monitor;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;

public class StartupReceiver extends BroadcastReceiver {
    private static final String TAG = "StartupReceiver";

    @Override
    public void onReceive(final Context context, final Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            MonitorJobService.schedule(context, PreferenceUtils.getUpdateInterval(context));
        } else {
            Log.d(TAG, "received unsupported Intent " + intent);
        }
    }

}
