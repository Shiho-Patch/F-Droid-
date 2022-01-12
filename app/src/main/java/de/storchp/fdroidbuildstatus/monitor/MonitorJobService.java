package de.storchp.fdroidbuildstatus.monitor;

import static android.os.Build.VERSION;
import static android.os.Build.VERSION_CODES;
import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toSet;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.util.Log;

import androidx.core.content.ContextCompat;

import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.Date;
import java.util.Objects;

import de.storchp.fdroidbuildstatus.BaseApplication;
import de.storchp.fdroidbuildstatus.R;
import de.storchp.fdroidbuildstatus.api.FDroidAPI;
import de.storchp.fdroidbuildstatus.api.FDroidBuildRun;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.AppNotification;
import de.storchp.fdroidbuildstatus.utils.NotificationUtils;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MonitorJobService extends JobService {

    private static final String TAG = MonitorJobService.class.getSimpleName();

    private static final int JOB_ID = 1000;

    public static void schedule(final Context context) {
        final var jobScheduler = ContextCompat.getSystemService(context, JobScheduler.class);
        assert jobScheduler != null;
        jobScheduler.cancel(JOB_ID); // cancel previous scheduled job

        if (!PreferenceUtils.isUpdateCheckEnabled(context)) {
            Log.i(TAG, "MonitorService disabled");
            return;
        }

        final var builder = new JobInfo.Builder(JOB_ID, new ComponentName(context, MonitorJobService.class));
        final var updateInterval = PreferenceUtils.getUpdateInterval(context);
        builder.setPeriodic(updateInterval)
               .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        if (VERSION.SDK_INT >= VERSION_CODES.O) {
            builder.setRequiresBatteryNotLow(true);
        }
        jobScheduler.schedule(builder.build());
        Log.i(TAG, "MonitorService scheduled for " + updateInterval + " millis interval");
    }

    @Override
    public boolean onStartJob(final JobParameters params) {
        Log.i(TAG, "MonitorService job started");
        final var baseApplication = (BaseApplication) getApplication();

        final var buildRunType = PreferenceUtils.getBuildCheckType(this);
        final var buildStatusCall = buildRunType.getBuildRun(baseApplication.getFDroidAPI());

        buildStatusCall.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull final Call<FDroidBuildRun> call, @NotNull final Response<FDroidBuildRun> response) {
                Log.d(TAG, "build status response: " + response.isSuccessful());
                if (response.isSuccessful()) {
                    assert response.body() != null;
                    processBuildRun(response.body(), FDroidAPI.getLastModified(response), baseApplication, buildRunType);
                } else {
                    Log.e(TAG, "MonitorService failed with " + response.errorBody());
                }
                jobFinished(params, false);
            }

            @Override
            public void onFailure(@NotNull final Call<FDroidBuildRun> call, @NotNull final Throwable t) {
                Log.e(TAG, "MonitorService failed", t);
                jobFinished(params, false);
            }
        });
        return true;
    }

    private void processBuildRun(final FDroidBuildRun buildRun, final Date lastModified, final BaseApplication baseApplication, final de.storchp.fdroidbuildstatus.model.BuildRunType buildRunType) {
        final var oldBuildRun = baseApplication.getDbAdapter().loadBuildRuns(Collections.singleton(buildRunType)).get(buildRunType);
        buildRun.setLastModified(lastModified);
        buildRun.setBuildRunType(buildRunType);
        buildRun.setLastUpdated(new Date());
        Log.d(TAG, "oldBuild Last-Modified: " + (oldBuildRun != null ? oldBuildRun.getLastModified() : "") + ", newBuildRun Last-Modified: " + buildRun.getLastModified());
        if (oldBuildRun == null || !oldBuildRun.getLastModified().equals(buildRun.getLastModified())) {
            Log.d(TAG, "New build detected " + buildRun.getLastModified());
            baseApplication.getDbAdapter().saveBuildRun(buildRun);
            final var favourites = baseApplication.getDbAdapter().getFavourites();
            if (PreferenceUtils.isNotifyFavouritesOnly(MonitorJobService.this)) {
                final var notifiedApps = baseApplication.getDbAdapter().getNotificationsFor(buildRunType, buildRun.getStartTimestamp());
                final var newFavoriteApps = buildRun.getAllBuilds().stream()
                        .map(i -> new AppNotification(i.getId(), i.getCurrentVersionCode()))
                        .filter(a -> favourites.containsKey(a.getId()) && !notifiedApps.contains(a))
                        .collect(toSet());
                if (!newFavoriteApps.isEmpty()) {
                    if (newFavoriteApps.size() <= 3) {
                        final var names = newFavoriteApps.stream()
                                .map(a -> favourites.get(a.getId()))
                                .filter(Objects::nonNull)
                                .map(App::getDisplayName)
                                .collect(joining(", "));
                        NotificationUtils.createNewBuildNotification(MonitorJobService.this, getString(R.string.new_build_notification_fav_names, names));
                    } else {
                        NotificationUtils.createNewBuildNotification(MonitorJobService.this, getString(R.string.new_build_notification_favs, newFavoriteApps.size()));
                    }
                    notifiedApps.addAll(newFavoriteApps);
                    baseApplication.getDbAdapter().saveNotifications(buildRunType, buildRun.getStartTimestamp(), notifiedApps);
                }
            } else {
                NotificationUtils.createNewBuildNotification(MonitorJobService.this, getString(R.string.new_build_notification));
            }
        }
    }

    @Override
    public boolean onStopJob(final JobParameters params) {
        return true;
    }
}
