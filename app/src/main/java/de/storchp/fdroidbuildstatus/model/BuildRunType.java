package de.storchp.fdroidbuildstatus.model;

import de.storchp.fdroidbuildstatus.FDroidAPI;
import retrofit2.Call;

public enum BuildRunType {

    NONE {
        public Call<BuildRun> getBuildRun(final FDroidAPI api) {
            throw new IllegalStateException("");
        }
    },
    FINISHED {
        public Call<BuildRun> getBuildRun(final FDroidAPI api) {
            return api.getFinishedBuildRun();
        }
    },
    RUNNING {
        public Call<BuildRun> getBuildRun(final FDroidAPI api) {
            return api.getRunningBuildRun();
        }
    };

    public abstract Call<BuildRun> getBuildRun(final FDroidAPI api);
}
