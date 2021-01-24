package de.storchp.fdroidbuildstatus.model;

import de.storchp.fdroidbuildstatus.FDroidAPI;
import retrofit2.Call;

public enum BuildCheckType {

    FINISHED_BUILDS {
        public Call<BuildStatus> getBuildStatus(final FDroidAPI api) {
            return api.getFinishedBuildStatus();
        }
    },
    RUNNING_BUILDS {
        public Call<BuildStatus> getBuildStatus(final FDroidAPI api) {
            return api.getRunningBuildStatus();
        }
    },
    MERGED_BUILDS {
        public Call<BuildStatus> getBuildStatus(final FDroidAPI api) {
            // TODO call both and merge
            return api.getRunningBuildStatus();
        }
    };

    public abstract Call<BuildStatus> getBuildStatus(final FDroidAPI api);
}
