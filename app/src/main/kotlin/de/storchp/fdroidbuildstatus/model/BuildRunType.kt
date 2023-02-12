package de.storchp.fdroidbuildstatus.model;

import java.util.Date;

import de.storchp.fdroidbuildstatus.R;
import de.storchp.fdroidbuildstatus.adapter.ApiCallback;
import de.storchp.fdroidbuildstatus.adapter.fdroid.FdroidBuildRun;
import de.storchp.fdroidbuildstatus.adapter.fdroid.FdroidClient;
import de.storchp.fdroidbuildstatus.utils.Constants;

public enum BuildRunType {

    RUNNING(true, R.drawable.ic_directions_run_24px) {
        @Override
        public void getBuildRun(FdroidClient fdroidClient, ApiCallback<FdroidBuildRun> callback) {
            fdroidClient.getRunningBuildRun(callback);
        }

        @Override
        public boolean needsUpdate(long lastModifiedTime, Date lastUpdated) {
            return System.currentTimeMillis() - lastModifiedTime > Constants.TIME.ONE_HOUR
                    && lastUpdateExpired(lastUpdated);
        }

    },
    FINISHED(true, R.drawable.ic_history_24px) {
        @Override
        public void getBuildRun(FdroidClient fdroidClient, ApiCallback<FdroidBuildRun> callback) {
            fdroidClient.getFinishedBuildRun(callback);
        }

        @Override
        public boolean needsUpdate(long lastModifiedTime, Date lastUpdated) {
            return System.currentTimeMillis() - lastModifiedTime > Constants.TIME.ONE_DAY
                    && lastUpdateExpired(lastUpdated);
        }
    },
    NONE(false, 0) {
        @Override
        public void getBuildRun(FdroidClient fdroidClient, ApiCallback<FdroidBuildRun> callback) {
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

    public abstract void getBuildRun(FdroidClient fdroidClient, ApiCallback<FdroidBuildRun> callback);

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
