package de.storchp.fdroidbuildstatus.monitor;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.util.Log;

import androidx.core.content.ContextCompat;

import org.jetbrains.annotations.NotNull;

import de.storchp.fdroidbuildstatus.BaseApplication;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;
import de.storchp.fdroidbuildstatus.model.BuildStatus;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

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
               .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
               .setRequiresDeviceIdle(true);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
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
                    final BuildStatus buildStatus = response.body();
                    baseApplication.getDbAdapter().updateApps(buildStatus.getSuccessfulBuilds());
                    PreferenceUtils.setLastUpdate(MonitorJobService.this, System.currentTimeMillis());
                    buildStatus.merge(baseApplication.getDbAdapter().getApps());
                    baseApplication.setBuildStatus(buildStatus);

                    // TODO: send notification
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

    @Override
    public boolean onStopJob(final JobParameters params) {
        return true;
    }
}
