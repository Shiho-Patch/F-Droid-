package de.storchp.fdroidbuildstatus;

import de.storchp.fdroidbuildstatus.model.BuildStatus;
import retrofit2.Call;
import retrofit2.http.GET;

public interface FDroidAPI {

    @GET("/repo/status/build.json")
    Call<BuildStatus> getBuildStatus();

}
