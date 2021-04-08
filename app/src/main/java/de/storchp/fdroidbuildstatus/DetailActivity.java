package de.storchp.fdroidbuildstatus;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.Map;

import de.storchp.fdroidbuildstatus.databinding.ActivityDetailBinding;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.NotFoundBuildItem;
import de.storchp.fdroidbuildstatus.model.PublishedVersions;
import de.storchp.fdroidbuildstatus.model.SuccessBuildItem;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static de.storchp.fdroidbuildstatus.utils.DrawableUtils.setMenuIconTint;

public class DetailActivity extends AppCompatActivity {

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

        onNewIntent(getIntent());
    }

    @Override
    protected void onNewIntent(final Intent intent) {
        super.onNewIntent(intent);

        if (intent != null) {
            final String id = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_ID);
            final String versionCode = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_VERSION_CODE);
            buildItem = baseApplication.getDbAdapter().loadBuildItem(id, versionCode);

            if (buildItem == null) {
                buildItem = new NotFoundBuildItem(id, getString(R.string.not_found_build_item_name));
                buildItem.setDisabled(baseApplication.getDbAdapter().isDisabled(id));
                buildItem.setNeedsUpdate(baseApplication.getDbAdapter().isNeedsUpdate(id));
            }

            binding.appName.setText(buildItem.getAppName());
            binding.appPackage.setText(buildItem.getId());
            binding.appVersion.setText(buildItem.getFullVersion(this));
            if (buildItem.getLog() != null) {
                setBuildLog(buildItem.getLog(), buildItem.getId(), buildItem.getCurrentVersionCode());
            } else if (buildItem instanceof SuccessBuildItem) {
                fetchBuildLog(buildItem.getId(), buildItem.getCurrentVersionCode());
            }
            DrawableUtils.setIconWithTint(this, binding.statusIcon, buildItem.getStatus().getIconRes(), binding.appName.getCurrentTextColor());
            DrawableUtils.setIconWithTint(this, binding.disabledIcon, R.drawable.ic_disabled_by_default_black_24dp, binding.appName.getCurrentTextColor());
            DrawableUtils.setIconWithTint(this, binding.needsUpdateIcon, R.drawable.ic_upgrade_black_24dp, binding.appName.getCurrentTextColor());
            DrawableUtils.setIconWithTint(this, binding.favouriteIcon, buildItem.getFavouriteIcon(), binding.appName.getCurrentTextColor());
            DrawableUtils.setIconWithTint(this, binding.buildRunType, buildItem.getBuildRunType().getIconRes(), binding.appName.getCurrentTextColor());

            binding.disabledIcon.setVisibility(buildItem.isDisabled() ? View.VISIBLE : View.GONE);
            binding.needsUpdateIcon.setVisibility(buildItem.isNeedsUpdate() ? View.VISIBLE : View.GONE);

            fetchPublishedVersions(buildItem.getId());
        }
    }

    private void fetchPublishedVersions(final String id) {
        final Call<PublishedVersions> call = baseApplication.getFDroidAPI().getPublishedVersions(id);

        call.enqueue(new Callback<PublishedVersions>() {
            @Override
            public void onResponse(@NotNull final Call<PublishedVersions> call, @NotNull final Response<PublishedVersions> response) {
                if (response.isSuccessful()) {
                    Log.d(TAG, "loaded published versions");
                    final PublishedVersions publishedVersions = response.body();
                    if (publishedVersions != null) {
                        final StringBuilder versions = new StringBuilder(getResources().getString(R.string.published_versions));
                        for (final PublishedVersions.PublishedPackage version : publishedVersions.getPackages()) {
                            versions.append("\n- ")
                                    .append(version.getVersionName())
                                    .append(" (")
                                    .append(version.getVersionCode())
                                    .append(")");
                        }
                        binding.publishedVersions.setText(versions);
                    }
                } else if (response.code() == 404) {
                    binding.publishedVersions.setText(R.string.published_versions_none);
                } else {
                    Log.d(TAG, "server contact failed");
                    Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_published_versions_failed, response), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NotNull final Call<PublishedVersions> call, @NotNull final Throwable t) {
                Log.e(TAG, "error", t);
                Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_published_versions_failed, t.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void fetchBuildLog(final String id, final String versionCode) {
        final Call<ResponseBody> call = baseApplication.getFDroidAPI().getBuildLog(id, versionCode);

        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(@NotNull final Call<ResponseBody> call, @NotNull final Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.d(TAG, "loaded logfile");
                    try {
                        final ResponseBody body = response.body();
                        if (body != null) {
                            final String log = body.string();
                            setBuildLog(log, null, null);
                            baseApplication.getDbAdapter().updateBuildLog(id, versionCode, log);
                        }
                    } catch (final IOException e) {
                        Log.d(TAG, "get response body failed", e);
                    }
                } else {
                    Log.d(TAG, "server contact failed");
                    Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_build_log_failed, response), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NotNull final Call<ResponseBody> call, @NotNull final Throwable t) {
                Log.e(TAG, "error", t);
                Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_build_log_failed, t.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setBuildLog(final String log, final String id, final String versionCode) {
        Log.d(TAG, "Log.size: " + log.length());
        final String[] lines = log.split("\n");
        binding.buildLog.setAdapter(new ArrayAdapter<>(this, R.layout.item_logline, lines));
        if (lines.length == 1 && id != null && versionCode != null) {
            // we might have an incomplete build log with only 1 line, fetch again
            fetchBuildLog(id, versionCode);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(final Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        setMenuIconTint(this, menu, R.id.action_open, R.color.design_default_color_on_primary);
        setMenuIconTint(this, menu, R.id.action_metadata, R.color.design_default_color_on_primary);
        setMenuIconTint(this, menu, R.id.action_source, R.color.design_default_color_on_primary);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(final MenuItem item) {
        final int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        if (id == R.id.action_open) {
            final Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildItem.getFdroidUri()));
            startActivity(intent);
            return true;
        } else if (id == R.id.action_metadata) {
            final Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildItem.getMetadataUri()));
            startActivity(intent);
            return true;
        } else if (id == R.id.action_source) {
            try {
                final Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildItem.getSourceCode()));
                startActivity(intent);
                return true;
            } catch (final Exception e) {
                Log.e(TAG, "Failed to start activity for SourceCode: " + buildItem.getSourceCode());
            }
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