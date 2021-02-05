package de.storchp.fdroidbuildstatus;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.Map;

import de.storchp.fdroidbuildstatus.databinding.ActivityDetailBinding;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.FailedBuildItem;
import de.storchp.fdroidbuildstatus.model.SuccessBuildItem;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static de.storchp.fdroidbuildstatus.utils.DrawableUtils.setMenuIconTint;

public class DetailActivity extends AppCompatActivity {

    private static final int BUFFER_SIZE = 4096;

    private static final String TAG = DetailActivity.class.getSimpleName();

    private ActivityDetailBinding binding;
    private BuildItem buildItem;
    private BaseApplication baseApplication;

    @Override
    protected void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        baseApplication = (BaseApplication) getApplication();
        final ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }
        binding.buildLog.setMovementMethod(new ScrollingMovementMethod());

        onNewIntent(getIntent());
    }

    @Override
    protected void onNewIntent(final Intent intent) {
        super.onNewIntent(intent);

        if (intent != null) {
            final String id = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_ID);
            final String versionCode = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_VERSION_CODE);
            buildItem = baseApplication.getDbAdapter().loadBuildItem(id, versionCode);

            if (buildItem != null) {
                binding.appName.setText(buildItem.getAppName());
                binding.appPackage.setText(buildItem.getId());
                binding.appVersion.setText(buildItem.getFullVersion(this));
                if (buildItem.getLog() != null) {
                    binding.buildLog.setText(buildItem.getLog());
                } else if (buildItem instanceof SuccessBuildItem) {
                    fetchBuildLog(buildItem.getId(), buildItem.getCurrentVersionCode());
                }
                DrawableUtils.setIconWithTint(this, binding.statusIcon, buildItem.getStatus().getIconRes(), binding.appName.getCurrentTextColor());
                DrawableUtils.setIconWithTint(this, binding.favouriteIcon, buildItem.getFavouriteIcon(), binding.appName.getCurrentTextColor());
                DrawableUtils.setIconWithTint(this, binding.buildRunType, buildItem.getBuildRunType().getIconRes(), binding.appName.getCurrentTextColor());
            }
        }
    }

    private void fetchBuildLog(final String id, final String versionCode) {
        final Call<ResponseBody> buildLog = baseApplication.getFDroidAPI().getBuildLog(id, versionCode);

        buildLog.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(final Call<ResponseBody> call, final Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.d(TAG, "loaded logfile");
                    try {
                        final String log = response.body().string();
                        binding.buildLog.setText(log);
                        baseApplication.getDbAdapter().updateBuildLog(id, versionCode, log);
                    } catch (final IOException e) {
                        Log.d(TAG, "get response body failed", e);
                    }
                } else {
                    Log.d(TAG, "server contact failed");
                }
            }

            @Override
            public void onFailure(final Call<ResponseBody> call, final Throwable t) {
                Log.e(TAG, "error", t);
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(final Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        setMenuIconTint(this, menu, R.id.action_open, R.color.design_default_color_on_primary);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(final MenuItem item) {
        final int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        if (id == R.id.action_open) {
            final Intent detailIntent = new Intent( Intent.ACTION_VIEW, Uri.parse("https://f-droid.org/packages/" + buildItem.getId()));
            startActivity(detailIntent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public void toggleFavourite(final View view) {
        baseApplication.getDbAdapter().toggleFavourite(buildItem.getId());
        final Map<String, App> apps = baseApplication.getDbAdapter().getApps();
        buildItem.merge(apps);
        DrawableUtils.setIconWithTint(this, binding.favouriteIcon, buildItem.getFavouriteIcon(), binding.appName.getCurrentTextColor());
    }

}