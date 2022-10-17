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
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import de.storchp.fdroidbuildstatus.api.Build;
import de.storchp.fdroidbuildstatus.api.FDroidAPI;
import de.storchp.fdroidbuildstatus.api.GitlabAPI;
import de.storchp.fdroidbuildstatus.api.Metadata;
import de.storchp.fdroidbuildstatus.api.PublishedVersions;
import de.storchp.fdroidbuildstatus.databinding.ActivityDetailBinding;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.AppBuild;
import de.storchp.fdroidbuildstatus.model.BuildLoadType;
import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.model.BuildlogType;
import de.storchp.fdroidbuildstatus.model.MetadataLinkType;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;
import de.storchp.fdroidbuildstatus.utils.FormatUtils;
import de.storchp.fdroidbuildstatus.utils.LoglinesBuffer;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DetailActivity extends AppCompatActivity {

    private static final String TAG = DetailActivity.class.getSimpleName();
    public static final String BUNDLE_PUBLISHED_VERSION = "PUBLISHED_VERSION";
    public static final String BUNDLE_METADATA_VERSION = "METADATA_VERSION";

    private ActivityDetailBinding binding;
    private App app;
    private BaseApplication baseApplication;
    private final AtomicInteger runningFetches = new AtomicInteger(0);
    private AppBuild appBuild;
    private String publishedVersionText;
    private String metadataVersionText;
    private DetailAppBuildListAdapter detailAppBuildListAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        baseApplication = (BaseApplication) getApplication();
        var actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        binding.favouriteIcon.setOnClickListener(this::toggleFavourite);

        getSupportFragmentManager().setFragmentResultListener(MetadataLinkTypeFragment.METADATA_LINK_TYPE_REQUEST, this, (requestKey, bundle) -> {
            var metadataLinkType = MetadataLinkType.valueOf(bundle.getString(MetadataLinkTypeFragment.METADATA_LINK_TYPE_RESULT));
            if (metadataLinkType.getMetadataBaseUri() != null) {
                openMetadataLink(metadataLinkType);
            }
        });
        getSupportFragmentManager().setFragmentResultListener(BuildlogTypeFragment.BUILDLOG_TYPE_REQUEST, this, (requestKey, bundle) -> {
            var buildlogType = BuildlogType.valueOf(bundle.getString(BuildlogTypeFragment.BUILDLOG_TYPE_RESULT));
            if (buildlogType.getExtension() != null) {
                onBuildlogDownload(buildlogType);
            }
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString(BUNDLE_PUBLISHED_VERSION, publishedVersionText);
        outState.putString(BUNDLE_METADATA_VERSION, metadataVersionText);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        publishedVersionText = savedInstanceState.getString(BUNDLE_PUBLISHED_VERSION);
        metadataVersionText = savedInstanceState.getString(BUNDLE_METADATA_VERSION);
    }

    @Override
    protected void onResume() {
        super.onResume();

        var intent = getIntent();
        if (intent != null) {
            var id = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_ID);
            var versionCode = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_VERSION_CODE);
            var buildRunType = intent.getStringExtra(MainActivity.EXTRA_BUILD_ITEM_RUN_TYPE);
            app = baseApplication.getDbAdapter().loadAppBuilds(id, BuildLoadType.MERGED.getBuildRunTypes());

            if (app == null) {
                app = baseApplication.getDbAdapter().loadApp(id);
                if (app == null) {
                    app = App.builder().id(id).name(getString(R.string.not_found_build_item_name)).build();
                }
                app.getAppBuilds().add(AppBuild.builder().build());
            }

            binding.appName.setText(app.getName());
            binding.appId.setText(app.getId());

            DrawableUtils.setIconWithTint(this, binding.disabledIcon, R.drawable.ic_disabled_by_default_black_24dp, binding.appName.getCurrentTextColor());
            DrawableUtils.setIconWithTint(this, binding.needsUpdateIcon, R.drawable.ic_upgrade_black_24dp, binding.appName.getCurrentTextColor());
            DrawableUtils.setIconWithTint(this, binding.favouriteIcon, app.getFavouriteIcon(), binding.appName.getCurrentTextColor());

            binding.disabledIcon.setVisibility(app.isDisabled() ? View.VISIBLE : View.GONE);
            binding.needsUpdateIcon.setVisibility(app.isNeedsUpdate() ? View.VISIBLE : View.GONE);

            detailAppBuildListAdapter = new DetailAppBuildListAdapter(this, app.getAppBuilds());
            binding.builds.setAdapter(detailAppBuildListAdapter);
            int selectedPos = 0;
            if (versionCode != null && buildRunType != null) {
                selectedPos = detailAppBuildListAdapter.findPosBy(versionCode, BuildRunType.valueOf(buildRunType));
            }
            binding.builds.setItemChecked(selectedPos, true);

            onBuildSelected(detailAppBuildListAdapter.getItemForPosition(selectedPos));

            binding.builds.setOnItemClickListener((parent, view, position, itemId) -> onBuildSelected(detailAppBuildListAdapter.getItemForPosition(position)));

            fetchPublishedVersions(app.getId());
            fetchMetadata(app.getId());
        }
    }

    private void fetchMetadata(String id) {
        if (metadataVersionText != null) {
            binding.metadataVersion.setText(metadataVersionText);
            return;
        }
        startProgress();
        var call = GitlabAPI.create().getFdroidDataMetadata(id);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull Call<Metadata> call, @NotNull Response<Metadata> response) {
                if (response.isSuccessful()) {
                    Log.d(TAG, "loaded metadata versions");
                    var metadata = response.body();
                    if (metadata != null) {
                        metadata.getHighestVersion().ifPresent(
                                highestVersion -> {
                                    metadataVersionText = getString(R.string.metadata_version, FormatUtils.formatVersion(highestVersion.getVersionCode(), highestVersion.getVersionName()));
                                    binding.metadataVersion.setText(metadataVersionText);
                                });

                        app.setName(metadata.getAppName());
                        binding.appName.setText(app.getName());
                        app.setSourceCode(metadata.getSourceCode());

                        baseApplication.getDbAdapter().updateApp(id, metadata);

                        for (int i = 0; i < detailAppBuildListAdapter.getCount(); i++) {
                            var appBuild = detailAppBuildListAdapter.getItemForPosition(i);
                            if (appBuild.getVersion() == null) {
                                appBuild.setVersion(metadata.getBuilds().stream()
                                        .filter(build -> build.getVersionCode().equals(appBuild.getVersionCode())).findAny()
                                        .map(Build::getVersionName).orElse(null));
                            }
                        }
                        detailAppBuildListAdapter.notifyDataSetChanged();
                    }
                } else if (response.code() == 404) {
                    metadataVersionText = getString(R.string.metadata_version_none);
                    binding.metadataVersion.setText(metadataVersionText);
                } else {
                    Log.d(TAG, "server contact failed");
                    Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_metadata_versions_failed, response), Toast.LENGTH_LONG).show();
                }
                stopProgress();
            }

            @Override
            public void onFailure(@NotNull Call<Metadata> call, @NotNull Throwable t) {
                Log.e(TAG, "error", t);
                Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_metadata_versions_failed, t.getMessage()), Toast.LENGTH_LONG).show();
                stopProgress();
            }
        });
    }

    private void onBuildSelected(AppBuild selectedAppBuild) {
        this.appBuild = selectedAppBuild;
        if (appBuild.getBuildRunType().isUpdatable()) {
            binding.logLabel.setVisibility(View.VISIBLE);
            binding.logDownloadButton.setVisibility(View.VISIBLE);
            binding.logDownloadButton.setOnClickListener(v -> onBuildlogDownload(PreferenceUtils.getBuildlogType(this)));
            DrawableUtils.setIconWithTint(this, binding.logDownloadButton, R.drawable.ic_download, binding.logLabel.getCurrentTextColor());

            String log = null;
            try {
                log = baseApplication.getDbAdapter().getBuildLog(app.getId(), appBuild.getVersionCode(), appBuild.getBuildRunType());
            } catch (Exception e) {
                Log.e(TAG, "Error downloading logfile from database", e);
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
            new ActivityResultContracts.CreateDocument("text/plain"),
            result -> {
                try {
                    fetchBuildLog(app.getId(), appBuild.getVersionCode(), appBuild.getBuildRunType(), (id, versionCode, buildRunType, reader) -> {
                        var writer = new BufferedWriter(new FileWriter(getContentResolver().openFileDescriptor(result, "w").getFileDescriptor()));
                        reader.lines().forEach(line -> {
                            try {
                                writer.write(line);
                                writer.newLine();
                            } catch (IOException exception) {
                                throw new RuntimeException(exception);
                            }
                        });
                        writer.close();
                    });
                } catch (Exception e) {
                    Log.e(TAG, "Error downloading logfile to Document URI", e);
                    Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_build_log_failed, e.getMessage()), Toast.LENGTH_LONG).show();
                }
            });


    private void onBuildlogDownload(BuildlogType buildlogType) {
        switch (buildlogType) {
            case GZ:
                startActivity(new Intent(Intent.ACTION_VIEW, FDroidAPI.logUri(app.getId(), appBuild.getVersionCode())));
                break;
            case LOG:
                downloadLogResultLauncher.launch(String.format("%s_%s.log", app.getId(), appBuild.getVersionCode()));
                break;
            default:
                BuildlogTypeFragment buildlogTypeFragment = new BuildlogTypeFragment();
                buildlogTypeFragment.show(getSupportFragmentManager(), BuildlogTypeFragment.BUILDLOG_TYPE_REQUEST);
        }
    }

    private void fetchPublishedVersions(String id) {
        if (publishedVersionText != null) {
            binding.publishedVersions.setText(publishedVersionText);
            return;
        }
        startProgress();
        var call = baseApplication.getFDroidAPI().getPublishedVersions(id);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull Call<PublishedVersions> call, @NotNull Response<PublishedVersions> response) {
                if (response.isSuccessful()) {
                    Log.d(TAG, "loaded published versions");
                    var publishedVersions = response.body();
                    if (publishedVersions != null) {
                        publishedVersionText = getResources().getString(R.string.published_versions) +
                                publishedVersions.getPackages().stream()
                                        .map(version -> "\n\u00B7 " + FormatUtils.formatVersion(version.getVersionCode(), version.getVersionName()))
                                        .collect(Collectors.joining());
                        binding.publishedVersions.setText(publishedVersionText);
                    }
                } else if (response.code() == 404) {
                    publishedVersionText = getString(R.string.published_versions_none);
                    binding.publishedVersions.setText(publishedVersionText);
                } else {
                    Log.d(TAG, "server contact failed");
                    Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_published_versions_failed, response), Toast.LENGTH_LONG).show();
                }
                stopProgress();
            }

            @Override
            public void onFailure(@NotNull Call<PublishedVersions> call, @NotNull Throwable t) {
                Log.e(TAG, "error", t);
                Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_published_versions_failed, t.getMessage()), Toast.LENGTH_LONG).show();
                stopProgress();
            }
        });
    }

    private interface LogConsumer {
        void consume(String id, String versionCode, BuildRunType buildRunType, BufferedReader reader) throws IOException;
    }

    private class UILogConsumer implements LogConsumer {

        @Override
        public void consume(String id, String versionCode, BuildRunType buildRunType, BufferedReader reader) {
            var buffer = new LoglinesBuffer(PreferenceUtils.getMaxLogLines(DetailActivity.this));
            reader.lines().forEach(buffer::add);
            var log = buffer.toString();
            setBuildLog(log, null, null, buildRunType, new UILogConsumer());
            baseApplication.getDbAdapter().updateBuildLog(id, versionCode, buildRunType, log);
        }
    }

    private void fetchBuildLog(String id, String versionCode, BuildRunType buildRunType, LogConsumer consumer) {
        startProgress();
        var call = baseApplication.getFDroidAPI().getBuildLog(id, versionCode);

        call.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull Call<ResponseBody> call, @NotNull Response<ResponseBody> response) {
                if (response.isSuccessful()) {
                    Log.d(TAG, "loaded logfile: " + call.request().url());
                    try {
                        var body = response.body();
                        if (body != null) {
                            consumer.consume(id, versionCode, buildRunType, new BufferedReader(body.charStream()));
                        }
                    } catch (Exception e) {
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
            public void onFailure(@NotNull Call<ResponseBody> call, @NotNull Throwable t) {
                Log.e(TAG, "Error fetching build log", t);
                Toast.makeText(DetailActivity.this, getResources().getString(R.string.loading_build_log_failed, t.getMessage()), Toast.LENGTH_LONG).show();
                stopProgress();
            }
        });
    }

    private void setBuildLog(String log, String id, String versionCode, BuildRunType buildRunType, LogConsumer logConsumer) {
        Log.d(TAG, "Log.size: " + log.length());
        var lines = log.split("\n");
        binding.buildLog.setAdapter(new ArrayAdapter<>(this, R.layout.item_logline, lines));
        if (lines.length == 1 && id != null && versionCode != null) {
            // we might have an incomplete build log with only 1 line, fetch again
            fetchBuildLog(id, versionCode, buildRunType, logConsumer);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(@NonNull Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        setMenuIconTint(this, menu, R.id.action_open, R.color.design_default_color_on_primary);
        setMenuIconTint(this, menu, R.id.action_metadata, R.color.design_default_color_on_primary);
        setMenuIconTint(this, menu, R.id.action_source, R.color.design_default_color_on_primary);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_open) {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(app.getFdroidUri())));
            return true;
        } else if (id == R.id.action_metadata) {
            var metadataLinkType = PreferenceUtils.getMetadataLinkType(this);
            if (metadataLinkType.getMetadataBaseUri() != null) {
                openMetadataLink(metadataLinkType);
            } else {
                var metadataLinkTypeFragment = new MetadataLinkTypeFragment();
                metadataLinkTypeFragment.show(getSupportFragmentManager(), MetadataLinkTypeFragment.METADATA_LINK_TYPE_REQUEST);
            }
            return true;
        } else if (id == R.id.action_source) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(app.getSourceCode())));
                return true;
            } catch (Exception e) {
                Log.e(TAG, "Failed to start activity for SourceCode: " + app.getSourceCode());
            }
        }
        return super.onOptionsItemSelected(item);
    }

    private void openMetadataLink(MetadataLinkType metadataLinkType) {
        var appBuild = (AppBuild) binding.builds.getSelectedItem();
        var metadataUri = app.getMetadataUri(metadataLinkType);
        if (appBuild != null) {
            metadataUri = appBuild.getMetadataUri(metadataLinkType, app.getId());
        }
        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(metadataUri)));
    }

    public void toggleFavourite(View view) {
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
