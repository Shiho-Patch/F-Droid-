package de.storchp.fdroidbuildstatus.monitor;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import org.jetbrains.annotations.NotNull;

import de.storchp.fdroidbuildstatus.BaseApplication;
import de.storchp.fdroidbuildstatus.MainActivity;
import de.storchp.fdroidbuildstatus.R;
import de.storchp.fdroidbuildstatus.model.BuildStatus;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static android.os.Build.VERSION;
import static android.os.Build.VERSION_CODES;

public class MonitorJobService extends JobService {

    private static final String TAG = MonitorJobService.class.getSimpleName();

    private static final int JOB_ID = 1000;

    public static void schedule(final Context context, final long interval) {
        final JobScheduler jobScheduler = ContextCompat.getSystemService(context, JobScheduler.class);
        jobScheduler.cancel(JOB_ID); // cancel previous scheduled job

        if (interval <= 0) {
            return; // job disabled
        }

        final ComponentName serviceComponent = new ComponentName(context, MonitorJobService.class);
        final JobInfo.Builder builder = new JobInfo.Builder(JOB_ID, serviceComponent);
        builder.setPeriodic(interval)
               .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        if (VERSION.SDK_INT >= VERSION_CODES.O) {
            builder.setRequiresBatteryNotLow(true);
        }
        jobScheduler.schedule(builder.build());
    }

    @Override
    public boolean onStartJob(final JobParameters params) {
        final BaseApplication baseApplication = (BaseApplication) getApplication();
        final Call<BuildStatus> buildStatusCall = baseApplication.getFDroidAPI().getBuildStatus();

        buildStatusCall.enqueue(new Callback<BuildStatus>() {
            @Override
            public void onResponse(@NotNull final Call<BuildStatus> call, @NotNull final Response<BuildStatus> response) {
                Log.e(TAG, "build status response: " + response.isSuccessful());
                if (response.isSuccessful()) {
                    final long lastEndTimestamp = PreferenceUtils.getLastEndTimestamp(MonitorJobService.this);
                    final BuildStatus oldBuildStatus = baseApplication.getBuildStatus();
                    final BuildStatus buildStatus = response.body();
                    PreferenceUtils.setLastUpdate(MonitorJobService.this, System.currentTimeMillis());
                    if (oldBuildStatus == null || oldBuildStatus.getEndTimestamp() != buildStatus.getEndTimestamp()) {
                        baseApplication.getDbAdapter().updateApps(buildStatus.getSuccessfulBuilds());
                        buildStatus.merge(baseApplication.getDbAdapter().getApps());
                        baseApplication.setBuildStatus(buildStatus);
                    }
                    if (lastEndTimestamp != buildStatus.getEndTimestamp()) {
                        PreferenceUtils.setLastEndTimestamp(MonitorJobService.this, buildStatus.getEndTimestamp());

                        // TODO: send notifications only if enabled by the user, optionally only notify on favourite apps
                        createNewBuildNotification();
                    }
                }
                jobFinished(params, false);
            }

            @Override
            public void onFailure(@NotNull final Call<BuildStatus> call, @NotNull final Throwable t) {
                Log.e(TAG, "Error loading build status", t);
                jobFinished(params, false);
            }
        });
        return true;
    }

    private void createNewBuildNotification() {
        createNotificationChannel();

        final Intent intent = new Intent(this, MainActivity.class);
        final PendingIntent pIntent = PendingIntent.getActivity(this, (int) System.currentTimeMillis(), intent, 0);

        final NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.new_build_notification))
                .setSmallIcon(R.drawable.ic_fdroid_buildstatus)
                .setContentIntent(pIntent)
                .setAutoCancel(true);

        final Notification notification = builder.build();
        final NotificationManager notificationManager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        notificationManager.notify(0, notification);
    }

    private static final String CHANNEL_ID = "general";

    private void createNotificationChannel() {
        if (VERSION.SDK_INT >= VERSION_CODES.O) {
            final NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            final NotificationChannel channel = new NotificationChannel(CHANNEL_ID, getString(R.string.channel_name), NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(getString(R.string.channel_description));
            channel.enableVibration(true);
            notificationManager.createNotificationChannel(channel);
        }
    }

    @Override
    public boolean onStopJob(final JobParameters params) {
        return true;
    }
}
