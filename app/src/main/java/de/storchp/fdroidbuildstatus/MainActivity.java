package de.storchp.fdroidbuildstatus;

import static de.storchp.fdroidbuildstatus.utils.DrawableUtils.setMenuIconTint;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;

import com.google.gson.GsonBuilder;

import org.jetbrains.annotations.NotNull;

import java.io.InputStreamReader;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.jar.JarEntry;
import java.util.jar.JarInputStream;

import de.storchp.fdroidbuildstatus.api.FDroidAPI;
import de.storchp.fdroidbuildstatus.api.FDroidBuildRun;
import de.storchp.fdroidbuildstatus.api.Index;
import de.storchp.fdroidbuildstatus.api.Update;
import de.storchp.fdroidbuildstatus.databinding.ActivityMainBinding;
import de.storchp.fdroidbuildstatus.databinding.MainListHeaderBinding;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildLoadType;
import de.storchp.fdroidbuildstatus.model.BuildRun;
import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.monitor.MonitorJobService;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;
import de.storchp.fdroidbuildstatus.utils.FormatUtils;
import de.storchp.fdroidbuildstatus.utils.NotificationUtils;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_BUILD_ITEM_ID = "EXTRA_BUILD_ITEM_ID";
    public static final String EXTRA_BUILD_ITEM_VERSION_CODE = "EXTRA_BUILD_ITEM_VERSION_CODE";
    public static final String EXTRA_BUILD_ITEM_RUN_TYPE = "EXTRA_BUILD_ITEM_RUN_TYPE";

    private static final String DATA_FILE_NAME = "index-v1.json";
    private static final String TAG = MainActivity.class.getSimpleName();
    private static final String F_DROID_ORG_PACKAGES = "://f-droid.org/packages/";
    private static final String LIST_INSTANCE_STATE = "LIST_INSTANCE_STATE";

    private ActivityMainBinding binding;
    private MainListHeaderBinding headerBinding;
    private MainAppListAdapter adapter;
    private BaseApplication baseApplication;

    private final AtomicInteger runningFetches = new AtomicInteger(0);

    private String lastSearch;
    private Parcelable listInstanceState;

    final ActivityResultLauncher<Intent> detailActivityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (adapter != null) {
                    adapter.notifyDataSetChanged();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        headerBinding = MainListHeaderBinding.inflate((getLayoutInflater()));
        binding.buildList.addHeaderView(headerBinding.getRoot());

        baseApplication = (BaseApplication) getApplication();

        binding.buildList.setOnItemClickListener((parent, view, position, id) -> {
            var detailIntent = new Intent(this, DetailActivity.class);
            detailIntent.putExtra(EXTRA_BUILD_ITEM_ID, adapter.getItemForPosition(position).getId());
            detailActivityResultLauncher.launch(detailIntent);
        });

        binding.buildList.setOnItemLongClickListener((parent, view, position, id) -> {
            var item = adapter.getItemForPosition(position);
            if (getString(R.string.not_found_build_item_name).equals(item.getName())) {
                new AlertDialog.Builder(MainActivity.this)
                        .setIcon(R.mipmap.ic_launcher)
                        .setTitle(R.string.app_name)
                        .setMessage(getApplicationContext().getString(R.string.add_not_found_app_as_favourite, item.getId()))
                        .setNeutralButton(R.string.ok, (dialog, which) -> toggleFavourite(item)).create().show();
            } else {
                toggleFavourite(item);
            }
            return true;
        });

        headerBinding.buildStatusHeadFinished.setOnClickListener((buttonView) -> {
            var buildRunTypes = PreferenceUtils.getBuildLoadType(this).getBuildRunTypes();

            if (!buildRunTypes.contains(BuildRunType.FINISHED)) {
                changeBuildLoadType(BuildLoadType.MERGED);
            } else {
                if (buildRunTypes.contains(BuildRunType.RUNNING)) {
                    changeBuildLoadType(BuildLoadType.RUNNING);
                } else {
                    Toast.makeText(MainActivity.this, R.string.at_list_one_build_load_type, Toast.LENGTH_LONG).show();
                }
            }
        });

        headerBinding.buildStatusHeadRunning.setOnClickListener((buttonView) -> {
            var buildRunTypes = PreferenceUtils.getBuildLoadType(this).getBuildRunTypes();
            if (!buildRunTypes.contains(BuildRunType.RUNNING)) {
                changeBuildLoadType(BuildLoadType.MERGED);
            } else if (buildRunTypes.contains(BuildRunType.FINISHED)) {
                changeBuildLoadType(BuildLoadType.FINISHED);
            } else {
                Toast.makeText(MainActivity.this, R.string.at_list_one_build_load_type, Toast.LENGTH_LONG).show();
            }
        });

        NotificationUtils.cancelNotification(this);

        if (getIntent() != null) {
            onNewIntent(getIntent());
        }

        loadUpdate();
        if (!PreferenceUtils.isRepoIndexLoaded(this)) {
            loadIndex();
        }

        if (savedInstanceState != null) {
            listInstanceState = savedInstanceState.getParcelable(LIST_INSTANCE_STATE);
        }
    }

    private void loadUpdate() {
        if (System.currentTimeMillis() - PreferenceUtils.getLastUpdateLoaded(this) < Constants.TIME.ONE_DAY) {
            return; // use cached data
        }

        startProgress();
        var updateCall = baseApplication.getFDroidAPI().getUpdate();
        updateCall.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull Call<Update> call, @NotNull Response<Update> response) {
                var update = response.body();
                if (response.isSuccessful() && update != null) {
                    baseApplication.getDbAdapter().saveUpdate(update);
                    PreferenceUtils.setLastUpdateLoaded(MainActivity.this, System.currentTimeMillis());
                    reloadList(PreferenceUtils.getBuildLoadType(MainActivity.this), null);
                } else {
                    Log.e(TAG, "Error loading update: " + response.message());
                    Toast.makeText(getBaseContext(), getString(R.string.load_update_failed, response.message()), Toast.LENGTH_LONG).show();
                }
                stopProgress();
            }

            @Override
            public void onFailure(@NotNull Call<Update> call, @NotNull Throwable t) {
                Log.e(TAG, "Error loading update", t);
                stopProgress();
                Toast.makeText(getBaseContext(), getString(R.string.load_update_failed, t.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void loadIndex() {
        new AlertDialog.Builder(MainActivity.this)
                .setIcon(R.mipmap.ic_launcher)
                .setTitle(R.string.app_name)
                .setMessage(R.string.load_index_question)
                .setNegativeButton(R.string.not_now, ((dialog, which) -> PreferenceUtils.setRepoIndexLoaded(MainActivity.this)))
                .setNeutralButton(R.string.download, (dialog, which) -> fetchIndex())
                .create()
                .show();
    }

    private void fetchIndex() {
        startProgress();
        var indexCall = baseApplication.getFDroidAPI().getIndex();
        indexCall.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull Call<ResponseBody> call, @NotNull Response<ResponseBody> response) {
                var body = response.body();
                if (response.isSuccessful() && body != null) {
                    try {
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

                            if (indexEntry != null) {
                                var index = new GsonBuilder().create().fromJson(new InputStreamReader(jarFile), Index.class);
                                baseApplication.getDbAdapter().updateApps(index.getApps());
                                PreferenceUtils.setRepoIndexLoaded(MainActivity.this);
                                refreshList();
                                Toast.makeText(getBaseContext(), getString(R.string.load_index_success, index.getApps().size()), Toast.LENGTH_LONG).show();
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error loading repo index", e);
                        Toast.makeText(getBaseContext(), getString(R.string.load_index_failed, e.getMessage()), Toast.LENGTH_LONG).show();
                    }
                } else {
                    Log.e(TAG, "Error loading repo index: " + response.message());
                    Toast.makeText(getBaseContext(), getString(R.string.load_index_failed, response.message()), Toast.LENGTH_LONG).show();
                }
                stopProgress();
            }

            @Override
            public void onFailure(@NotNull Call<ResponseBody> call, @NotNull Throwable t) {
                Log.e(TAG, "Error loading repo index", t);
                stopProgress();
                Toast.makeText(getBaseContext(), getString(R.string.load_index_failed, t.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshList();
        if (listInstanceState != null) {
            binding.buildList.onRestoreInstanceState(listInstanceState);
        }
        initBuildLoadTypeButtons(PreferenceUtils.getBuildLoadType(this));
    }

    private void changeBuildLoadType(BuildLoadType buildLoadType) {
        PreferenceUtils.setBuildLoadType(this, buildLoadType);
        initBuildLoadTypeButtons(buildLoadType);
        loadData(buildLoadType, false);
    }

    private void initBuildLoadTypeButtons(BuildLoadType buildLoadType) {
        var buildRunTypes = buildLoadType.getBuildRunTypes();
        int colorPrimary = ContextCompat.getColor(this, R.color.colorPrimary);
        int colorDisabled = ContextCompat.getColor(this, R.color.disabled);
        headerBinding.buildStatusHeadFinished.setBackgroundColor(buildRunTypes.contains(BuildRunType.FINISHED) ? colorPrimary : colorDisabled);
        headerBinding.buildStatusHeadRunning.setBackgroundColor(buildRunTypes.contains(BuildRunType.RUNNING) ? colorPrimary : colorDisabled);
    }

    private void toggleFavourite(App item) {
        item.setFavourite(!item.isFavourite());
        baseApplication.getDbAdapter().toggleFavourite(item.getId());
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        if (Intent.ACTION_SEARCH.equals(intent.getAction())) {
            lastSearch = intent.getStringExtra(SearchManager.QUERY);
        } else if (Intent.ACTION_SEND.equals(intent.getAction())) {
            var text = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (text != null) {
                int pos = text.indexOf(F_DROID_ORG_PACKAGES);
                if (pos > 0) {
                    lastSearch = text.substring(pos + F_DROID_ORG_PACKAGES.length());
                }
            }
        } else if (intent.getData() != null && Intent.ACTION_VIEW.equals(intent.getAction())) {
            var data = intent.getData();
            var path = data.getPath();
            String packageName = null;
            if (data.isHierarchical()) {
                var host = data.getHost();
                if (host == null) {
                    return;
                }
                switch (host) {
                    case "f-droid.org":
                    case "www.f-droid.org":
                    case "staging.f-droid.org":
                        if (path.startsWith("/app/") || path.startsWith("/packages/")
                                || path.matches("^/[a-z][a-z][a-zA-Z_-]*/packages/.*")) {
                            // http://f-droid.org/app/packageName
                            packageName = data.getLastPathSegment();
                        }
                        break;
                    case "details":
                        // market://details?id=app.id
                        packageName = data.getQueryParameter("id");
                        break;
                }
            } else if ("fdroid.app".equals(data.getScheme())) {
                // fdroid.app:app.id
                packageName = data.getSchemeSpecificPart();
            }

            if (!TextUtils.isEmpty(packageName)) {
                Log.d(TAG, "launched via app link for '" + packageName + "'");
                lastSearch = packageName;
            }
        }
    }

    private void loadData(BuildLoadType buildLoadType, boolean forceUpdate) {
        var buildRuns = baseApplication.getDbAdapter().loadBuildRuns(buildLoadType.getBuildRunTypes());
        reloadList(buildLoadType, buildRuns);

        buildLoadType.getBuildRunTypes().stream()
                .filter(BuildRunType::isUpdatable)
                .filter(b -> {
                    BuildRun buildRun = buildRuns.get(b);
                    return forceUpdate || buildRun == null || buildRun.needsUpdate();
                })
                .forEach(this::fetchData);
    }

    private void fetchData(BuildRunType buildRunType) {
        var buildStatusCall = buildRunType.getBuildRun(baseApplication.getFDroidAPI());
        startProgress();

        buildStatusCall.enqueue(new Callback<>() {
            @Override
            public void onResponse(@NotNull Call<FDroidBuildRun> call, @NotNull Response<FDroidBuildRun> response) {
                var buildRun = response.body();
                if (response.isSuccessful() && buildRun != null) {
                    buildRun.setLastModified(FDroidAPI.getLastModified(response));
                    buildRun.setLastUpdated(new Date());
                    buildRun.setBuildRunType(buildRunType);
                    baseApplication.getDbAdapter().saveBuildRun(buildRun);
                    reloadList(PreferenceUtils.getBuildLoadType(MainActivity.this), null);
                    stopProgress();
                }
            }

            @Override
            public void onFailure(@NotNull Call<FDroidBuildRun> call, @NotNull Throwable t) {
                Log.e(TAG, "Error loading build status", t);
                stopProgress();
                Toast.makeText(getBaseContext(), getString(R.string.update_failed, t.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void reloadList(BuildLoadType buildLoadType, Map<BuildRunType, BuildRun> cachedBuildRuns) {
        setBuildStatusText(cachedBuildRuns != null ? cachedBuildRuns : baseApplication.getDbAdapter().loadBuildRuns(buildLoadType.getBuildRunTypes()));

        adapter = new MainAppListAdapter(MainActivity.this, baseApplication.getDbAdapter(), buildLoadType.getBuildRunTypes());
        binding.buildList.setAdapter(adapter);

        if (!TextUtils.isEmpty(lastSearch)) {
            searchList(lastSearch);
        }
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

    private void setBuildStatusText(Map<BuildRunType, BuildRun> buildRuns) {
        var buildRunRunning = buildRuns.get(BuildRunType.RUNNING);
        if (buildRunRunning != null) {
            if (!"build".equals(buildRunRunning.getSubcommand())) {
                headerBinding.buildStatusHeadRunning.setText(getString(R.string.build_status_head_running_with_subcommand, buildRunRunning.getSubcommand()));
            } else {
                headerBinding.buildStatusHeadRunning.setText(R.string.build_status_head_running);
            }
            headerBinding.buildStatusStartRunning.setText(FormatUtils.formatShortDateTime(buildRunRunning.getStartTimestamp()));
            headerBinding.buildStatusEndRunning.setText(buildRunRunning.getEndTimestamp() > 0 ? FormatUtils.formatShortDateTime(buildRunRunning.getEndTimestamp()) : "");
            headerBinding.buildStatusLastModifiedRunning.setText(FormatUtils.formatShortDateTime(buildRunRunning.getLastModified().getTime()));
            headerBinding.buildStatusSuccessfulRunning.setText(String.valueOf(buildRunRunning.getSuccessCount()));
            headerBinding.buildStatusFailedRunning.setText(String.valueOf(buildRunRunning.getFailedCount()));
        } else {
            headerBinding.buildStatusHeadRunning.setText(R.string.build_status_head_running);
            headerBinding.buildStatusStartRunning.setText("");
            headerBinding.buildStatusEndRunning.setText("");
            headerBinding.buildStatusLastModifiedRunning.setText("");
            headerBinding.buildStatusSuccessfulRunning.setText("");
            headerBinding.buildStatusFailedRunning.setText("");
        }
        var buildRunFinished = buildRuns.get(BuildRunType.FINISHED);
        if (buildRunFinished != null) {
            headerBinding.buildStatusStartFinished.setText(FormatUtils.formatShortDateTime(buildRunFinished.getStartTimestamp()));
            headerBinding.buildStatusEndFinished.setText(FormatUtils.formatShortDateTime(buildRunFinished.getEndTimestamp()));
            headerBinding.buildStatusLastModifiedFinished.setText(FormatUtils.formatShortDateTime(buildRunFinished.getLastModified().getTime()));
            headerBinding.buildStatusSuccessfulFinished.setText(String.valueOf(buildRunFinished.getSuccessCount()));
            headerBinding.buildStatusFailedFinished.setText(String.valueOf(buildRunFinished.getFailedCount()));
            if (buildRunFinished.isMaxBuildTimeReached()) {
                DrawableUtils.setCompoundDrawablesRight(this, headerBinding.buildStatusEndFinished,
                        R.drawable.ic_error_outline_24px, headerBinding.buildStatusEnd.getCurrentTextColor());
                headerBinding.buildStatusEndFinished.setCompoundDrawablePadding(5);
            } else {
                headerBinding.buildStatusEndFinished.setCompoundDrawables(null, null, null, null);
            }
        } else {
            headerBinding.buildStatusStartFinished.setText("");
            headerBinding.buildStatusEndFinished.setText("");
            headerBinding.buildStatusEndFinished.setCompoundDrawables(null, null, null, null);
            headerBinding.buildStatusLastModifiedFinished.setText("");
            headerBinding.buildStatusSuccessfulFinished.setText("");
            headerBinding.buildStatusFailedFinished.setText("");
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);

        setMenuIconTint(this, menu, R.id.action_search, R.color.design_default_color_on_primary);
        setMenuIconTint(this, menu, R.id.action_refresh, R.color.design_default_color_on_primary);

        var searchMenu = menu.findItem(R.id.action_search);
        searchMenu.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override
            public boolean onMenuItemActionExpand(MenuItem arg0) {
                return true;
            }

            @Override
            public boolean onMenuItemActionCollapse(MenuItem arg0) {
                // fix #17
                invalidateOptionsMenu();
                return true;
            }
        });

        var searchView = (SearchView) searchMenu.getActionView();
        searchView.setSearchableInfo(((SearchManager) getSystemService(Context.SEARCH_SERVICE)).getSearchableInfo(getComponentName()));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {

            @Override
            public boolean onQueryTextSubmit(String s) {
                Log.d(TAG, "onQueryTextSubmit: " + s);
                searchList(s);
                return false;
            }

            @Override
            public boolean onQueryTextChange(String s) {
                Log.d(TAG, "onQueryTextChange: " + s);
                searchList(s);
                return false;
            }

        });

        return true;
    }

    private void searchList(String search) {
        this.lastSearch = search;
        adapter.getFilter().filter(search);
    }

    ActivityResultLauncher<Intent> settingsActivityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    refreshList();
                    // update monitoring service after setting changes
                    MonitorJobService.schedule(MainActivity.this);
                }
            });

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_settings) {
            settingsActivityResultLauncher.launch(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_refresh) {
            loadData(PreferenceUtils.getBuildLoadType(this), true);
            return true;
        } else if (id == R.id.action_legend) {
            LegendFragment legendFragment = new LegendFragment();
            legendFragment.show(getSupportFragmentManager(), "LEGEND");
            return true;
        } else if (id == R.id.action_about) {
            AppInfoFragment appInfoFragment = new AppInfoFragment();
            appInfoFragment.show(getSupportFragmentManager(), "APP_INFO");
            return true;
        } else if (id == R.id.action_load_index) {
            loadIndex();
        }
        return super.onOptionsItemSelected(item);
    }

    private void refreshList() {
        var buildLoadType = PreferenceUtils.getBuildLoadType(this);
        initBuildLoadTypeButtons(buildLoadType);
        loadData(buildLoadType, false);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putParcelable(LIST_INSTANCE_STATE, binding.buildList.onSaveInstanceState());
    }

    @Override
    protected void onPause() {
        super.onPause();
        listInstanceState = binding.buildList.onSaveInstanceState();
    }

}