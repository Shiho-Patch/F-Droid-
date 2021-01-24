package de.storchp.fdroidbuildstatus;

import android.app.AlertDialog;
import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

import de.storchp.fdroidbuildstatus.databinding.ActivityMainBinding;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildCheckType;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.BuildStatus;
import de.storchp.fdroidbuildstatus.model.NotFoundBuildItem;
import de.storchp.fdroidbuildstatus.utils.FormatUtils;
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static de.storchp.fdroidbuildstatus.utils.DrawableUtils.setMenuIconTint;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_BUILD_ITEM = "EXTRA_BUILD_ITEM";
    private static final String DIALOG_TAG = "APP_INFO";
    private static final String TAG = MainActivity.class.getSimpleName();
    private static final String F_DROID_ORG_PACKAGES = "://f-droid.org/packages/";

    private ActivityMainBinding binding;
    private BuildListAdapter adapter;
    private BaseApplication baseApplication;

    @Override
    protected void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        baseApplication = (BaseApplication) getApplication();
        loadData(false);

        binding.buildList.setOnItemClickListener((parent, view, position, id) -> {
            final BuildItem item = adapter.getItemForPosition(position);
            if (item instanceof NotFoundBuildItem) {
                return;
            }
            final Intent detailIntent = new Intent( this, DetailActivity.class );
            detailIntent.putExtra(EXTRA_BUILD_ITEM, item);
            startActivityForResult(detailIntent, 0);
        });

        binding.buildList.setOnItemLongClickListener((parent, view, position, id) -> {
            final BuildItem item = adapter.getItemForPosition(position);
            if (item instanceof NotFoundBuildItem) {
                new AlertDialog.Builder(MainActivity.this)
                        .setIcon(R.mipmap.ic_launcher)
                        .setTitle(R.string.app_name)
                        .setMessage(getApplicationContext().getString(R.string.add_not_found_app_as_favourite, item.getId()))
                        .setNeutralButton(R.string.ok, (dialog, which) -> {
                            addToFavourites(item);
                        }).create().show();
            } else {
                addToFavourites(item);
            }
            return true;
        });

        if (getIntent() != null) {
            onNewIntent(getIntent());
        }
    }

    private void addToFavourites(final BuildItem item) {
        baseApplication.getDbAdapter().toggleFavourite(item.getId());
        adapter.merge(baseApplication.getDbAdapter().getApps());
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onNewIntent(final Intent intent) {
        super.onNewIntent(intent);

        if (Intent.ACTION_SEARCH.equals(intent.getAction())) {
            final String query = intent.getStringExtra(SearchManager.QUERY);
            updateList(query);
        } else if (Intent.ACTION_SEND.equals(intent.getAction())) {
            final String text = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (text != null) {
                final int pos = text.indexOf(F_DROID_ORG_PACKAGES);
                if (pos > 0) {
                    final String packageName = text.substring(pos + F_DROID_ORG_PACKAGES.length());
                    updateList(packageName);
                }
            }
        } else if (intent.getData() != null && Intent.ACTION_VIEW.equals(intent.getAction())) {
            final Uri data = intent.getData();
            final String scheme = data.getScheme();
            final String path = data.getPath();
            String packageName = null;
            if (data.isHierarchical()) {
                final String host = data.getHost();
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
            } else if ("fdroid.app".equals(scheme)) {
                // fdroid.app:app.id
                packageName = data.getSchemeSpecificPart();
            }

            if (!TextUtils.isEmpty(packageName)) {
                Log.d(TAG, "FDroid launched via app link for '" + packageName + "'");
                updateList(packageName);
            }
        }
    }

    private void loadData(final boolean forceUpdate) {
        if (!forceUpdate && !baseApplication.needsUpdate()) {
            final BuildStatus buildStatus = baseApplication.getBuildStatus();
            buildStatus.merge(baseApplication.getDbAdapter().getApps());
            adapter = new BuildListAdapter(MainActivity.this, buildStatus);
            binding.buildList.setAdapter(adapter);
            setBuildStatusText(buildStatus);
            return;
        }

        final BuildCheckType buildCheckType = PreferenceUtils.getBuildCheckType(this);
        final Call<BuildStatus> buildStatusCall = buildCheckType.getBuildStatus(baseApplication.getFDroidAPI());
        binding.progressBar.setVisibility(View.VISIBLE);

        buildStatusCall.enqueue(new Callback<BuildStatus>() {
            @Override
            public void onResponse(@NotNull final Call<BuildStatus> call, @NotNull final Response<BuildStatus> response) {
                final BuildStatus buildStatus;
                if (response.isSuccessful()) {
                    buildStatus = response.body();
                    buildStatus.setLastModified(FDroidAPI.getLastModified(response));
                    setBuildStatusText(buildStatus);
                    baseApplication.getDbAdapter().updateApps(buildStatus.getSuccessfulBuilds());
                    PreferenceUtils.setLastUpdate(MainActivity.this, System.currentTimeMillis());
                    binding.progressBar.setVisibility(View.GONE);
                } else {
                    buildStatus = new BuildStatus();
                    binding.buildStatus.setText(getString(R.string.update_failed, response.message()));
                }
                final Map<String, App> apps = baseApplication.getDbAdapter().getApps();
                buildStatus.merge(apps);
                adapter = new BuildListAdapter(MainActivity.this, buildStatus);
                binding.buildList.setAdapter(adapter);
                baseApplication.setBuildStatus(buildStatus);
            }

            @Override
            public void onFailure(@NotNull final Call<BuildStatus> call, @NotNull final Throwable t) {
                final Map<String, App> apps = baseApplication.getDbAdapter().getApps();
                binding.buildStatus.setText(getString(R.string.update_failed, t.getMessage()));
                final BuildStatus status = new BuildStatus();
                status.merge(apps);
                baseApplication.setBuildStatus(status);
                adapter = new BuildListAdapter(MainActivity.this, status);
                binding.buildList.setAdapter(adapter);
                binding.progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Error loading build status", t);
                Toast.makeText(getBaseContext(), getString(R.string.update_failed, t.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setBuildStatusText(final BuildStatus buildStatus) {
        binding.buildStatus.setText(getString(R.string.build_status,
                FormatUtils.formatShortDateTime(buildStatus.getStartTimestamp()),
                buildStatus.getEndTimestamp() > 0 ? FormatUtils.formatShortDateTime(buildStatus.getEndTimestamp()) : "",
                buildStatus.getLastModified() != null ? FormatUtils.formatShortDateTime(buildStatus.getLastModified().getTime()) : "",
                buildStatus.getSuccessfulBuilds().size(),
                buildStatus.getFailedBuilds().size()));
    }

    @Override
    public boolean onCreateOptionsMenu(final Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);

        setMenuIconTint(this, menu, R.id.action_search, R.color.design_default_color_on_primary);
        setMenuIconTint(this, menu, R.id.action_refresh, R.color.design_default_color_on_primary);

        final SearchManager manager = (SearchManager) getSystemService(Context.SEARCH_SERVICE);
        final MenuItem searchMenu = menu.findItem(R.id.action_search);
        final SearchView search = (SearchView) searchMenu.getActionView();
        search.setSearchableInfo(manager.getSearchableInfo(getComponentName()));
        search.setOnQueryTextListener(new SearchView.OnQueryTextListener() {

            @Override
            public boolean onQueryTextSubmit(final String s) {
                Log.d(TAG, "onQueryTextSubmit: " + s);
                updateList(s);
                return false;
            }

            @Override
            public boolean onQueryTextChange(final String s) {
                Log.d(TAG, "onQueryTextChange: " + s);
                updateList(s);
                return false;
            }

        });

        return true;
    }

    private void updateList(final String search) {
        adapter.getFilter().filter(search);
    }

    @Override
    public boolean onOptionsItemSelected(final MenuItem item) {
        final int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_refresh) {
            loadData(true);
            return true;
        } else if (id == R.id.action_about) {
            final AppInfoFragment appInfoFragment = new AppInfoFragment();
            appInfoFragment.show(getSupportFragmentManager(), DIALOG_TAG);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(final int requestCode, final int resultCode, @Nullable final Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (adapter != null) {
            adapter.merge(baseApplication.getDbAdapter().getApps());
            adapter.notifyDataSetChanged();
        }
    }

}