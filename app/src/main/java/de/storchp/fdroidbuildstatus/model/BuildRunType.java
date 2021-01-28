package de.storchp.fdroidbuildstatus.model;

import de.storchp.fdroidbuildstatus.FDroidAPI;
import retrofit2.Call;

public enum BuildRunType {

    NONE(false) {
        @Override
        public Call<BuildRun> getBuildRun(final FDroidAPI api) {
            throw new IllegalStateException("");
        }

        @Override
        public boolean needsUpdate(final long lastModifiedTime) {
            return false;
        }
    },
    FINISHED(true) {
        @Override
        public Call<BuildRun> getBuildRun(final FDroidAPI api) {
            return api.getFinishedBuildRun();
        }

        @Override
        public boolean needsUpdate(final long lastModifiedTime) {
            return System.currentTimeMillis() - lastModifiedTime > ONE_DAY_IN_MILLIS;
        }
    },
    RUNNING(true) {
        @Override
        public Call<BuildRun> getBuildRun(final FDroidAPI api) {
            return api.getRunningBuildRun();
        }

        @Override
        public boolean needsUpdate(final long lastModifiedTime) {
            return System.currentTimeMillis() - lastModifiedTime > ONE_HOUR;
        }
    };

    private static final long ONE_DAY_IN_MILLIS = 1000 * 60 * 60 * 24;
    private static final long ONE_HOUR = 1000 * 60 * 60;
    private final boolean updateable;

    BuildRunType(final boolean updateable) {
        this.updateable = updateable;
    }

    public abstract Call<BuildRun> getBuildRun(final FDroidAPI api);

    public abstract boolean needsUpdate(final long lastModifiedTime);

    public boolean isUpdateable() {
        return updateable;
    }

}
