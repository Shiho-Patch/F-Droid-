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
import java.util.Map;
import java.util.Objects;

import de.storchp.fdroidbuildstatus.BaseApplication;
import de.storchp.fdroidbuildstatus.R;
import de.storchp.fdroidbuildstatus.adapter.db.DbAdapter;
import de.storchp.fdroidbuildstatus.adapter.fdroid.FDroidBuildRun;
import de.storchp.fdroidbuildstatus.adapter.fdroid.FdroidApi;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.AppNotification;
import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.utils.NotificationUtils;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MonitorJobService extends JobService {

    private static final String TAG = MonitorJobService.class.getSimpleName();

    private static final int JOB_ID = 1000;

    public static void schedule(Context context) {
        var jobScheduler = ContextCompat.getSystemService(context, JobScheduler.class);
        assert jobScheduler != null;
        jobScheduler.cancel(JOB_ID); // cancel previous scheduled job

        if (!PreferenceUtils.isUpdateCheckEnabled(context)) {
            Log.i(TAG, "MonitorService disabled");
            return;
        }

        var builder = new JobInfo.Builder(JOB_ID, new ComponentName(context, MonitorJobService.class));
        var updateInterval = PreferenceUtils.getUpdateInterval(context);
        builder.setPeriodic(updateInterval)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        if (VERSION.SDK_INT >= VERSION_CODES.O) {
            builder.setRequiresBatteryNotLow(true);
        }
        jobScheduler.schedule(builder.build());
        Log.i(TAG, "MonitorService scheduled for " + updateInterval + " millis interval");
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        Log.i(TAG, "MonitorService job started");
        var baseApplication = (BaseApplication) getApplication();

        var buildRunType = PreferenceUtils.getBuildCheckType(this);
        var buildStatusCall = buildRunType.getBuildRun(baseApplication.getFdroidApi());

        buildStatusCall.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull Call<FDroidBuildRun> call, @NotNull Response<FDroidBuildRun> response) {
                Log.d(TAG, "build status response: " + response.isSuccessful());
                if (response.isSuccessful()) {
                    assert response.body() != null;
                    processBuildRun(response.body(), FdroidApi.getLastModified(response), baseApplication.getDbAdapter(), buildRunType);
                } else {
                    Log.e(TAG, "MonitorService failed with " + response.errorBody());
                }
                jobFinished(params, false);
            }

            @Override
            public void onFailure(@NotNull Call<FDroidBuildRun> call, @NotNull Throwable t) {
                Log.e(TAG, "MonitorService failed", t);
                jobFinished(params, false);
            }
        });
        return true;
    }

    private void processBuildRun(FDroidBuildRun buildRun, Date lastModified, DbAdapter dbAdapter, BuildRunType buildRunType) {
        var oldBuildRun = dbAdapter.loadBuildRuns(Collections.singleton(buildRunType)).get(buildRunType);
        Log.d(TAG, "oldBuild Last-Modified: " + (oldBuildRun != null ? oldBuildRun.getLastModified() : "") + ", newBuildRun Last-Modified: " + lastModified);
        if (oldBuildRun == null || !oldBuildRun.getLastModified().equals(lastModified)) {
            dbAdapter.saveBuildRun(buildRun, buildRunType, lastModified);
            var favourites = dbAdapter.getFavourites();
            if (PreferenceUtils.isNotifyFavouritesOnly(MonitorJobService.this)) {
                notifyFavourites(buildRun, dbAdapter, buildRunType, favourites);
            } else {
                NotificationUtils.createNewBuildNotification(MonitorJobService.this, getString(R.string.new_build_notification));
            }
        }
    }

    private void notifyFavourites(final FDroidBuildRun buildRun, final DbAdapter dbAdapter, final BuildRunType buildRunType, final Map<String, App> favourites) {
        var notifiedApps = dbAdapter.getNotificationsFor(buildRunType, buildRun.getStartTimestamp());
        var newFavoriteApps = buildRun.getAllBuilds().stream()
                .map(i -> AppNotification.builder().id(i.getId()).versionCode(i.getCurrentVersionCode()).build())
                .filter(a -> favourites.containsKey(a.getId()) && !notifiedApps.contains(a))
                .collect(toSet());
        if (!newFavoriteApps.isEmpty()) {
            if (newFavoriteApps.size() <= 3) {
                var names = newFavoriteApps.stream()
                        .map(a -> favourites.get(a.getId()))
                        .filter(Objects::nonNull)
                        .map(App::getDisplayName)
                        .collect(joining(", "));
                NotificationUtils.createNewBuildNotification(MonitorJobService.this, getString(R.string.new_build_notification_fav_names, names));
            } else {
                NotificationUtils.createNewBuildNotification(MonitorJobService.this, getString(R.string.new_build_notification_favs, newFavoriteApps.size()));
            }
            notifiedApps.addAll(newFavoriteApps);
            dbAdapter.saveNotifications(buildRunType, buildRun.getStartTimestamp(), notifiedApps);
        }
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return true;
    }
}
