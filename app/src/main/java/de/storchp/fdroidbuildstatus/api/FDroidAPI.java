package de.storchp.fdroidbuildstatus.api;

import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.gson.GsonBuilder;

import java.io.InputStreamReader;
import java.util.Date;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;

import de.storchp.fdroidbuildstatus.BuildConfig;
import de.storchp.fdroidbuildstatus.utils.UserAgentInterceptor;
import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Headers;
import retrofit2.http.Path;

public interface FDroidAPI {

    String TAG = FDroidAPI.class.getSimpleName();
    String FDROID_BASE_URL = "https://f-droid.org";
    String DATA_FILE_NAME = "index-v1.json";

    @Headers("Cache-Control: no-cache")
    @GET("/repo/status/build.json")
    Call<FDroidBuildRun> getFinishedBuildRun();

    @Headers("Cache-Control: no-cache")
    @GET("/repo/status/running.json")
    Call<FDroidBuildRun> getRunningBuildRun();

    @GET("/repo/status/update.json")
    Call<Update> getUpdate();

    @GET("/repo/{id}_{versionCode}.log.gz")
    Call<ResponseBody> getBuildLog(@Path("id") String id, @Path("versionCode") String versionCode);

    @GET("/api/v1/packages/{id}")
    Call<PublishedVersions> getPublishedVersions(@Path("id") String id);

    @GET("/repo/index-v1.jar")
    Call<ResponseBody> getIndex();

    static Date getLastModified(retrofit2.Response<FDroidBuildRun> response) {
        var date = response.headers().getDate("Last-Modified");
        if (date == null) {
            date = new Date(); // fallback
        }
        return date;
    }

    static Uri logUri(String id, String versionCode) {
        return Uri.parse(String.format("%s/repo/%s_%s.log.gz", FDroidAPI.FDROID_BASE_URL, id, versionCode));
    }

    static FDroidAPI create() {
        return create(FDROID_BASE_URL);
    }

    static FDroidAPI create(String baseUrl) {
        var gson = new GsonBuilder().registerTypeAdapter(FailedBuilds.class, new FailedBuilds.Deserializer());

        var loggingInterceptor = new HttpLoggingInterceptor();
        loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BASIC);

        var builder = new OkHttpClient.Builder()
                .addInterceptor(new UserAgentInterceptor());

        if (BuildConfig.DEBUG) {
            builder.addInterceptor(loggingInterceptor);
        }

        var retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(builder.build())
                .addConverterFactory(GsonConverterFactory.create(gson.create()))
                .build();

        return retrofit.create(FDroidAPI.class);
    }

    @NonNull
    static Index readIndex(Response<ResponseBody> response) throws Exception {
        var body = response.body();
        if (response.isSuccessful() && body != null) {
            try (var jarFile = new JarInputStream(body.byteStream(), true)) {
                JarEntry indexEntry = null;
                var entry = jarFile.getNextJarEntry();
                do {
                    if (entry.getName().equals(DATA_FILE_NAME)) {
                        indexEntry = entry;
                    } else {
                        entry = jarFile.getNextJarEntry();
                    }
                } while (indexEntry == null && entry != null);

                return new GsonBuilder().create().fromJson(new InputStreamReader(jarFile), Index.class);
            }
        } else {
            Log.e(TAG, "Error loading repo index: " + response.message());
            throw new RuntimeException(response.message());
        }
    }

}
