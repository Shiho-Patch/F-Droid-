package de.storchp.fdroidbuildstatus.monitor;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.util.Log;

import androidx.core.content.ContextCompat;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

import de.storchp.fdroidbuildstatus.BaseApplication;
import de.storchp.fdroidbuildstatus.FDroidAPI;
import de.storchp.fdroidbuildstatus.R;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildCheckType;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.BuildStatus;
import de.storchp.fdroidbuildstatus.utils.NotificationUtils;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static android.os.Build.VERSION;
import static android.os.Build.VERSION_CODES;

public class MonitorJobService extends JobService {

    private static final String TAG = MonitorJobService.class.getSimpleName();

    private static final int JOB_ID = 1000;

    public static void schedule(final Context context) {
        final boolean updateCheckEnabled = PreferenceUtils.isUpdateCheckEnabled(context);

        final JobScheduler jobScheduler = ContextCompat.getSystemService(context, JobScheduler.class);
        jobScheduler.cancel(JOB_ID); // cancel previous scheduled job

        if (!updateCheckEnabled) {
            return; // job disabled
        }

        final ComponentName serviceComponent = new ComponentName(context, MonitorJobService.class);
        final JobInfo.Builder builder = new JobInfo.Builder(JOB_ID, serviceComponent);
        builder.setPeriodic(PreferenceUtils.getUpdateInterval(context))
               .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        if (VERSION.SDK_INT >= VERSION_CODES.O) {
            builder.setRequiresBatteryNotLow(true);
        }
        jobScheduler.schedule(builder.build());
    }

    @Override
    public boolean onStartJob(final JobParameters params) {
        final BaseApplication baseApplication = (BaseApplication) getApplication();

        final BuildCheckType buildCheckType = PreferenceUtils.getBuildCheckType(this);
        final Call<BuildStatus> buildStatusCall = buildCheckType.getBuildStatus(baseApplication.getFDroidAPI());

        buildStatusCall.enqueue(new Callback<BuildStatus>() {
            @Override
            public void onResponse(@NotNull final Call<BuildStatus> call, @NotNull final Response<BuildStatus> response) {
                Log.e(TAG, "build status response: " + response.isSuccessful());
                if (response.isSuccessful()) {
                    final long lastModified = PreferenceUtils.getLastModified(MonitorJobService.this);
                    final BuildStatus oldBuildStatus = baseApplication.getBuildStatus();
                    final BuildStatus buildStatus = response.body();
                    buildStatus.setLastModified(FDroidAPI.getLastModified(response));
                    PreferenceUtils.setLastUpdate(MonitorJobService.this, System.currentTimeMillis());
                    if (oldBuildStatus == null || oldBuildStatus.getEndTimestamp() != buildStatus.getEndTimestamp()) {
                        baseApplication.getDbAdapter().updateApps(buildStatus.getSuccessfulBuilds());
                        buildStatus.merge(baseApplication.getDbAdapter().getApps());
                        baseApplication.setBuildStatus(buildStatus);
                    }
                    if (lastModified != buildStatus.getLastModified().getTime()) {
                        PreferenceUtils.setLastModified(MonitorJobService.this, buildStatus.getLastModified().getTime());
                        final boolean favouritesOnly = PreferenceUtils.isNotifyFavouritesOnly(MonitorJobService.this);
                        if (favouritesOnly) {
                            final Map<String, App> favouriteApps = baseApplication.getDbAdapter().getFavourites();
                            for (final BuildItem item : buildStatus.getAllBuilds(false)) {
                                if (favouriteApps.containsKey(item.getId())) {
                                    NotificationUtils.createNewBuildNotification(MonitorJobService.this, getString(R.string.new_build_notification_fav));
                                    break; // one notification is enough
                                }
                            }
                        } else {
                            NotificationUtils.createNewBuildNotification(MonitorJobService.this, getString(R.string.new_build_notification));
                        }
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

    @Override
    public boolean onStopJob(final JobParameters params) {
        return true;
    }
}
