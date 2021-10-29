package de.storchp.fdroidbuildstatus;

import static de.storchp.fdroidbuildstatus.utils.DrawableUtils.setMenuIconTint;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;

import de.storchp.fdroidbuildstatus.api.Build;
import de.storchp.fdroidbuildstatus.api.FDroidAPI;
import de.storchp.fdroidbuildstatus.api.GitlabAPI;
import de.storchp.fdroidbuildstatus.api.Metadata;
import de.storchp.fdroidbuildstatus.api.PublishedVersions;
import de.storchp.fdroidbuildstatus.databinding.ActivityDetailBinding;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.AppBuild;
import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.model.BuildlogType;
import de.storchp.fdroidbuildstatus.model.MetadataLinkType;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;
import de.storchp.fdroidbuildstatus.utils.FormatUtils;
import de.storchp.fdroidbuildstatus.utils.LoglinesBuffer;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;
import okhttp3.HttpUrl;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetailActivity extends AppCompatActivity {

    private static final String TAG = DetailActivity.class.getSimpleName();

    private ActivityDetailBinding binding;
    private App app;
    private BaseApplication baseApplication;
    private final AtomicInteger runningFetches = new AtomicInteger(0);
    private AppBuild appBuild;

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

        getSupportFragmentManager().setFragmentResultListener(MetadataLinkTypeFragment.METADATA_LINK_TYPE_REQUEST, this, (requestKey, bundle) -> {
            final MetadataLinkType metadataLinkType = MetadataLinkType.valueOf(bundle.getString(MetadataLinkTypeFragment.METADATA_LINK_TYPE_RESULT));
            if (metadataLinkType.getMetadataBaseUri() != null) {
                openMetadataLink(metadataLinkType);
            }
        });
        getSupportFragmentManager().setFragmentResultListener(BuildlogTypeFragment.BUILDLOG_TYPE_REQUEST, this, (requestKey, bundle) -> {
            final BuildlogType buildlogType = BuildlogType.valueOf(bundle.getString(BuildlogTypeFragment.BUILDLOG_TYPE_RESULT));
            if (buildlogType.getExtension() != null) {
                onBuildlogDownload(buildlogType);
            }
        });
    }

    @Override
    protected void onNewIntent(final Intent intent) {
        super.onNewIntent(intent);

        binding.favouriteIcon.setOnClickListener(this::toggleFavourite);

        if (intent != null) {
            final String id = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_ID);
            final String versionCode = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_VERSION_CODE);
            final String buildRunType = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_RUN_TYPE);
            app = baseApplication.getDbAdapter().loadAppBuilds(id, PreferenceUtils.getBuildLoadType(this).getBuildRunTypes());

            if (app == null) {
                app = baseApplication.getDbAdapter().loadApp(id);
                if (app == null) {
                    app = new App(id, getString(R.string.not_found_build_item_name));
                }
                app.getAppBuilds().add(new AppBuild());
            }

            binding.appName.setText(app.getName());
            binding.appId.setText(app.getId());

            DrawableUtils.setIconWithTint(this, binding.disabledIcon, R.drawable.ic_disabled_by_default_black_24dp, binding.appName.getCurrentTextColor());
            DrawableUtils.setIconWithTint(this, binding.needsUpdateIcon, R.drawable.ic_upgrade_black_24dp, binding.appName.getCurrentTextColor());
            DrawableUtils.setIconWithTint(this, binding.favouriteIcon, app.getFavouriteIcon(), binding.appName.getCurrentTextColor());

            binding.disabledIcon.setVisibility(app.isDisabled() ? View.VISIBLE : View.GONE);
            binding.needsUpdateIcon.setVisibility(app.isNeedsUpdate() ? View.VISIBLE : View.GONE);

            final DetailAppBuildListAdapter detailAppBuildListAdapter = new DetailAppBuildListAdapter(this, app.getAppBuilds());
            binding.builds.setAdapter(detailAppBuildListAdapter);
            int selectedPos = 0;
            if (versionCode != null) {
                selectedPos = detailAppBuildListAdapter.findPosBy(versionCode, BuildRunType.valueOf(buildRunType));
            }
            binding.builds.setItemChecked(selectedPos, true);

            onBuildSelected(detailAppBuildListAdapter.getItemForPosition(selectedPos));

            binding.builds.setOnItemClickListener((parent, view, position, itemId) -> onBuildSelected(detailAppBuildListAdapter.getItemForPosition(position)));

            fetchPublishedVersions(app.getId());
            fetchMetadataVersion(app.getId());
        }
    }

    private void fetchMetadataVersion(final String id) {
        startProgress();
        final Call<Metadata> call = GitlabAPI.create().getFdroidDataMetadata(id);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull final Call<Metadata> call, @NotNull final Response<Metadata> response) {
                if (response.isSuccessful()) {
                    Log.d(TAG, "loaded metadata versions");
                    final Metadata metadata = response.body();
                    if (metadata != null) {
                        final Build highestVersion = metadata.getHighestVersion();
                        binding.metadataVersion.setText(getString(R.string.metadata_version, FormatUtils.formatVersion(highestVersion.getVersionCode(), highestVersion.getVersionName())));
                    }
                } else if (response.code() == 404) {
                    binding.metadataVersion.setText(R.string.metadata_version_none);
                } else {
                    Log.d(TAG, "server contact failed");
                    Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_metadata_versions_failed, response), Toast.LENGTH_LONG).show();
                }
                stopProgress();
            }

            @Override
            public void onFailure(@NotNull final Call<Metadata> call, @NotNull final Throwable t) {
                Log.e(TAG, "error", t);
                Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_metadata_versions_failed, t.getMessage()), Toast.LENGTH_LONG).show();
                stopProgress();
            }
        });
    }

    private void onBuildSelected(final AppBuild selectedAppBuild) {
        this.appBuild = selectedAppBuild;
        if (appBuild.getBuildRunType().isUpdateable()) {
            binding.logLabel.setVisibility(View.VISIBLE);
            binding.logDownloadButton.setVisibility(View.VISIBLE);
            binding.logDownloadButton.setOnClickListener(v -> onBuildlogDownload(PreferenceUtils.getBuildlogType(this)));
            DrawableUtils.setIconWithTint(this, binding.logDownloadButton, R.drawable.ic_download, binding.logLabel.getCurrentTextColor());

            String log = null;
            try {
                log = baseApplication.getDbAdapter().getBuildLog(app.getId(), appBuild.getVersionCode(), appBuild.getBuildRunType());
            } catch (final Exception e) {
                Log.e(TAG,"Error downloading logfile from database", e);
                Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_build_log_failed, e.getMessage()), Toast.LENGTH_LONG).show();
            }
            if (log != null) {
                setBuildLog(log, app.getId(), appBuild.getVersionCode(), appBuild.getBuildRunType(), new UILogConsumer());
            } else {
                fetchBuildLog(app.getId(), appBuild.getVersionCode(), appBuild.getBuildRunType(), new UILogConsumer());
            }
        } else {
            binding.logLabel.setVisibility(View.GONE);
            binding.logDownloadButton.setVisibility(View.GONE);
        }
    }

    ActivityResultLauncher<String> downloadLogResultLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(),
            result -> {
                try {
                    fetchBuildLog(app.getId(), appBuild.getVersionCode(), appBuild.getBuildRunType(), (id, versionCode, buildRunType, reader) -> {
                        final BufferedWriter writer = new BufferedWriter(new FileWriter(getContentResolver().openFileDescriptor(result, "w").getFileDescriptor()));
                        String line = reader.readLine();
                        while (line != null) {
                            writer.write(line);
                            writer.newLine();
                            line = reader.readLine();
                        }
                        writer.close();
                    });
                } catch (Exception e) {
                    Log.e(TAG,"Error downloading logfile to Document URI", e);
                    Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_build_log_failed, e.getMessage()), Toast.LENGTH_LONG).show();
                }
            });


    private void onBuildlogDownload(final BuildlogType buildlogType) {
        // TODO: handle all types according to the BuildlogType enum
        if (buildlogType == BuildlogType.GZ) {
            startActivity(new Intent(Intent.ACTION_VIEW, FDroidAPI.logUri(app.getId(), appBuild.getVersionCode())));
        } else if (buildlogType == BuildlogType.LOG) {
            downloadLogResultLauncher.launch(String.format("%s_%s.log", app.getId(), appBuild.getVersionCode()));
        } else {
            final BuildlogTypeFragment buildlogTypeFragment = new BuildlogTypeFragment();
            buildlogTypeFragment.show(getSupportFragmentManager(), BuildlogTypeFragment.BUILDLOG_TYPE_REQUEST);
        }
    }

    private void fetchPublishedVersions(final String id) {
        startProgress();
        final Call<PublishedVersions> call = baseApplication.getFDroidAPI().getPublishedVersions(id);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull final Call<PublishedVersions> call, @NotNull final Response<PublishedVersions> response) {
                if (response.isSuccessful()) {
                    Log.d(TAG, "loaded published versions");
                    final PublishedVersions publishedVersions = response.body();
                    if (publishedVersions != null) {
                        final StringBuilder versions = new StringBuilder(getResources().getString(R.string.published_versions));
                        for (final PublishedVersions.PublishedPackage version : publishedVersions.getPackages()) {
                            versions.append("\n\u00B7 ")
                                    .append(FormatUtils.formatVersion(version.getVersionCode(), version.getVersionName()));
                        }
                        binding.publishedVersions.setText(versions);
                    }
                } else if (response.code() == 404) {
                    binding.publishedVersions.setText(R.string.published_versions_none);
                } else {
                    Log.d(TAG, "server contact failed");
                    Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_published_versions_failed, response), Toast.LENGTH_LONG).show();
                }
                stopProgress();
            }

            @Override
            public void onFailure(@NotNull final Call<PublishedVersions> call, @NotNull final Throwable t) {
                Log.e(TAG, "error", t);
                Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_published_versions_failed, t.getMessage()), Toast.LENGTH_LONG).show();
                stopProgress();
            }
        });
    }

    private interface LogConsumer {
        void consume(final String id, final String versionCode, final BuildRunType buildRunType, final BufferedReader reader) throws IOException;
    }

    private class UILogConsumer implements LogConsumer {

        @Override
        public void consume(final String id, final String versionCode, final BuildRunType buildRunType, final BufferedReader reader) throws IOException {
            String line = reader.readLine();
            final LoglinesBuffer buffer = new LoglinesBuffer(PreferenceUtils.getMaxLogLines(DetailActivity.this));
            while (line != null) {
                buffer.add(line);
                line = reader.readLine();
            }
            final String log = buffer.toString();
            setBuildLog(log, null, null, buildRunType, new UILogConsumer());
            baseApplication.getDbAdapter().updateBuildLog(id, versionCode, buildRunType, log);
        }
    }

    private void fetchBuildLog(final String id, final String versionCode, final BuildRunType buildRunType, final LogConsumer consumer) {
        startProgress();
        final Call<ResponseBody> call = baseApplication.getFDroidAPI().getBuildLog(id, versionCode);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull final Call<ResponseBody> call, @NotNull final Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    final HttpUrl url = call.request().url();
                    Log.d(TAG, "loaded logfile: " + url);
                    try {
                        final ResponseBody body = response.body();
                        if (body != null) {
                            consumer.consume(id, versionCode, buildRunType, new BufferedReader(body.charStream()));
                        }
                    } catch (final Exception e) {
                        Log.d(TAG, "get response body failed", e);
                        Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_build_log_failed, response), Toast.LENGTH_LONG).show();
                    }
                } else {
                    Log.d(TAG, "server contact failed");
                    Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_build_log_failed, response), Toast.LENGTH_LONG).show();
                }
                stopProgress();
            }

            @Override
            public void onFailure(@NotNull final Call<ResponseBody> call, @NotNull final Throwable t) {
                Log.e(TAG, "Error fetching build log", t);
                Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_build_log_failed, t.getMessage()), Toast.LENGTH_LONG).show();
                stopProgress();
            }
        });
    }

    private void setBuildLog(final String log, final String id, final String versionCode, final BuildRunType buildRunType, final LogConsumer logConsumer) {
        Log.d(TAG, "Log.size: " + log.length());
        final String[] lines = log.split("\n");
        binding.buildLog.setAdapter(new ArrayAdapter<>(this, R.layout.item_logline, lines));
        if (lines.length == 1 && id != null && versionCode != null) {
            // we might have an incomplete build log with only 1 line, fetch again
            fetchBuildLog(id, versionCode, buildRunType, logConsumer);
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
            final Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(app.getFdroidUri()));
            startActivity(intent);
            return true;
        } else if (id == R.id.action_metadata) {
            final MetadataLinkType metadataLinkType = PreferenceUtils.getMetadataLinkType(this);
            if (metadataLinkType.getMetadataBaseUri() != null) {
                openMetadataLink(metadataLinkType);
                return true;
            } else {
                final MetadataLinkTypeFragment metadataLinkTypeFragment = new MetadataLinkTypeFragment();
                metadataLinkTypeFragment.show(getSupportFragmentManager(), MetadataLinkTypeFragment.METADATA_LINK_TYPE_REQUEST);
                return true;
            }
        } else if (id == R.id.action_source) {
            try {
                final Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(app.getSourceCode()));
                startActivity(intent);
                return true;
            } catch (final Exception e) {
                Log.e(TAG, "Failed to start activity for SourceCode: " + app.getSourceCode());
            }
        }
        return super.onOptionsItemSelected(item);
    }

    private void openMetadataLink(final MetadataLinkType metadataLinkType) {
        final AppBuild appBuild = (AppBuild) binding.builds.getSelectedItem();
        String metadataUri = app.getMetadataUri(metadataLinkType);
        if (appBuild != null) {
            metadataUri = appBuild.getMetadataUri(metadataLinkType, app.getId());
        }
        final Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(metadataUri));
        startActivity(intent);
    }

    public void toggleFavourite(final View view) {
        app.setFavourite(!app.isFavourite());
        baseApplication.getDbAdapter().toggleFavourite(app.getId());
        DrawableUtils.setIconWithTint(this, binding.favouriteIcon, app.getFavouriteIcon(), binding.appName.getCurrentTextColor());
    }

    private void startProgress() {
        runningFetches.incrementAndGet();
        binding.progressBar.setVisibility(View.VISIBLE);
    }

    private void stopProgress() {
        if (runningFetches.decrementAndGet() == 0) {
            binding.progressBar.setVisibility(View.GONE);
        }
    }

}
