package de.storchp.fdroidbuildstatus.model;

import java.util.Date;

import de.storchp.fdroidbuildstatus.Constants;
import de.storchp.fdroidbuildstatus.R;
import de.storchp.fdroidbuildstatus.adapter.fdroid.FDroidBuildRun;
import de.storchp.fdroidbuildstatus.adapter.fdroid.FdroidApi;
import retrofit2.Call;

public enum BuildRunType {

    RUNNING(true, R.drawable.ic_directions_run_24px) {
        @Override
        public Call<FDroidBuildRun> getBuildRun(FdroidApi api) {
            return api.getRunningBuildRun();
        }

        @Override
        public boolean needsUpdate(long lastModifiedTime, Date lastUpdated) {
            return System.currentTimeMillis() - lastModifiedTime > Constants.TIME.ONE_HOUR
                    && lastUpdateExpired(lastUpdated);
        }

    },
    FINISHED(true, R.drawable.ic_history_24px) {
        @Override
        public Call<FDroidBuildRun> getBuildRun(FdroidApi api) {
            return api.getFinishedBuildRun();
        }

        @Override
        public boolean needsUpdate(long lastModifiedTime, Date lastUpdated) {
            return System.currentTimeMillis() - lastModifiedTime > Constants.TIME.ONE_DAY
                    && lastUpdateExpired(lastUpdated);
        }
    },
    NONE(false, 0) {
        @Override
        public Call<FDroidBuildRun> getBuildRun(FdroidApi api) {
            throw new IllegalStateException("");
        }

        @Override
        public boolean needsUpdate(long lastModifiedTime, Date lastUpdated) {
            return false;
        }
    };

    private final boolean updatable;
    private final int iconRes;

    BuildRunType(boolean updatable, int iconRes) {
        this.updatable = updatable;
        this.iconRes = iconRes;
    }

    public abstract Call<FDroidBuildRun> getBuildRun(FdroidApi api);

    public abstract boolean needsUpdate(long lastModifiedTime, Date lastUpdated);

    private static boolean lastUpdateExpired(Date lastUpdated) {
        return lastUpdated == null || System.currentTimeMillis() - lastUpdated.getTime() > Constants.TIME.ONE_HOUR;
    }

    public boolean isUpdatable() {
        return updatable;
    }

    public int getIconRes() {
        return iconRes;
    }
}
