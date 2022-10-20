package de.storchp.fdroidbuildstatus.gitlabapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import de.storchp.fdroidbuildstatus.BuildConfig;
import de.storchp.fdroidbuildstatus.utils.UserAgentInterceptor;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface GitlabAPI {

    @GET("/fdroid/fdroiddata/-/raw/master/metadata/{id}.yml")
    Call<Metadata> getFdroidDataMetadata(@Path("id") String id);

    static GitlabAPI create() {
        return create("https://gitlab.com");
    }

    static GitlabAPI create(String baseUrl) {
        var mapper = new ObjectMapper(new YAMLFactory());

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
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .build();

        return retrofit.create(GitlabAPI.class);
    }

}
