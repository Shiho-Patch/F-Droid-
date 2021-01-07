package de.storchp.fdroidbuildstatus;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.util.Set;

import de.storchp.fdroidbuildstatus.model.BuildStatus;
import de.storchp.fdroidbuildstatus.model.FailedBuildItem;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class BaseApplication extends Application {

    private static final String TAG = de.storchp.fdroidbuildstatus.BaseApplication.class.getSimpleName();
    private static final String PREF_FILE = "APP_PREF_FILE";
    private static final long ONE_HOUR = 1000 * 60 * 60;

    private FDroidAPI api;
    private SharedPreferences preferences;
    private DbAdapter dbAdapter;
    private long lastUpdate = 0;
    private BuildStatus buildStatus;

    @Override
    protected void attachBaseContext(final Context base) {
        super.attachBaseContext(base);
    }

    @Override
    public void onCreate() {
        super.onCreate();
        dbAdapter = new DbAdapter(this);
        dbAdapter.open();

        preferences = getSharedPreferences(PREF_FILE, MODE_PRIVATE);
    }

    public DbAdapter getDbAdapter() {
        return dbAdapter;
    }

    private void putBoolean(final int key, final boolean value) {
        final SharedPreferences.Editor editor = preferences.edit();
        editor.putBoolean(getString(key), value);
        editor.apply();
    }

    private void putString(final int key, final String value) {
        final SharedPreferences.Editor editor = preferences.edit();
        if (value == null) {
            editor.remove(getString(key));
        } else {
            editor.putString(getString(key), value.trim());
        }
        editor.apply();
    }

    private void putStringSet(final int key, final Set<String> value) {
        final SharedPreferences.Editor editor = preferences.edit();
        editor.putStringSet(getString(key), value);
        editor.apply();
    }

    private void putLong(final int key, final long value) {
        final SharedPreferences.Editor editor = preferences.edit();
        editor.putLong(getString(key), value);
        editor.apply();
    }

    private void putDouble(final int key, final double value) {
        final SharedPreferences.Editor editor = preferences.edit();
        editor.putLong(getString(key), Double.doubleToRawLongBits(value));
        editor.apply();
    }

    private double getDouble(final int key, final double defaultValue) {
        if ( !preferences.contains(getString(key)))
            return defaultValue;

        return Double.longBitsToDouble(preferences.getLong(getString(key), 0));
    }

    private Boolean getOptionalBoolean(final int key) {
        if (preferences.contains(getString(key))) {
            final String stringValue = preferences.getString(getString(key), "false");
            return Boolean.valueOf(stringValue);
        }
        return null;
    }

    public FDroidAPI getFDroidAPI() {
        if (api == null) {
            final GsonBuilder gson = new GsonBuilder();
            gson.registerTypeAdapter(FailedBuildItem.class, new FailedBuildItem.Deserializer());

            final HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

            final OkHttpClient.Builder builder = new OkHttpClient.Builder()
                    .addInterceptor(new UserAgentInterceptor(BuildConfig.APPLICATION_ID + "/" + BuildConfig.VERSION_NAME + "(" + BuildConfig.VERSION_CODE + "); Android " + Build.VERSION.RELEASE + "/" + Build.VERSION.SDK_INT));

            if (BuildConfig.DEBUG) {
                builder.addInterceptor(loggingInterceptor);
            }

            final OkHttpClient okHttp = builder.build();

            final Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl("https://f-droid.org")
                    .client(okHttp)
                    .addConverterFactory(GsonConverterFactory.create(gson.create()))
                    .build();

            api = retrofit.create(FDroidAPI.class);
        }
        return api;
    }

    private void putUri(final int key, final Uri uri) {
        putString(key, uri != null ? uri.toString() : null);
    }

    private Uri getUri(final String key) {
        return toUri(preferences.getString(key, null));
    }

    public Uri toUri(final String uriString) {
        try {
            return Uri.parse(uriString);
        } catch (final Exception ignored) {
            Log.e(TAG, "can't read Uri string " + uriString);
        }
        return null;
    }

    public void setLastUpdate(final long lastUpdate) {
        this.lastUpdate = lastUpdate;
    }

    public long getLastUpdate() {
        return lastUpdate;
    }

    public void setBuildStatus(final BuildStatus buildStatus) {
        this.buildStatus = buildStatus;
    }

    public BuildStatus getBuildStatus() {
        return buildStatus;
    }

    public boolean needsUpdate() {
        return buildStatus == null || lastUpdate == 0 || System.currentTimeMillis() - lastUpdate > ONE_HOUR;
    }

    /* This interceptor adds a custom User-Agent. */
    public static class UserAgentInterceptor implements Interceptor {

        private final String userAgent;

        public UserAgentInterceptor(final String userAgent) {
            this.userAgent = userAgent;
        }

        @Override
        public Response intercept(final Interceptor.Chain chain) throws IOException {
            final Request originalRequest = chain.request();
            final Request requestWithUserAgent = originalRequest.newBuilder()
                    .header("User-Agent", userAgent)
                    .build();
            return chain.proceed(requestWithUserAgent);
        }
    }

}
