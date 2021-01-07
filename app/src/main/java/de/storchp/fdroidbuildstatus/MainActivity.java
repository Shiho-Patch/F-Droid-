package de.storchp.fdroidbuildstatus;

import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;

import org.jetbrains.annotations.NotNull;

import java.util.Date;
import java.util.Map;

import de.storchp.fdroidbuildstatus.databinding.ActivityMainBinding;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.BuildStatus;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import static de.storchp.fdroidbuildstatus.Util.setMenuIconTint;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_BUILD_ITEM = "EXTRA_BUILD_ITEM";

    private static final String TAG = MainActivity.class.getSimpleName();

    private ActivityMainBinding binding;
    private BuildListAdapter adapter;
    private BaseApplication baseApplication;

    @Override
    protected void onCreate(final Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        baseApplication = (BaseApplication) getApplication();
        loadData();

        binding.buildList.setOnItemClickListener((parent, view, position, id) -> {
            final BuildItem item = adapter.getItemForPosition(position);
            final Intent detailIntent = new Intent( this, DetailActivity.class );
            detailIntent.putExtra(EXTRA_BUILD_ITEM, item);
            startActivityForResult(detailIntent, 0);
        });

        binding.buildList.setOnItemLongClickListener((parent, view, position, id) -> {
            final BuildItem item = adapter.getItemForPosition(position);
            baseApplication.getDbAdapter().toggleFavourite(item.getId());
            adapter.merge(baseApplication.getDbAdapter().getApps());
            adapter.notifyDataSetChanged();
            return true;
        });
    }

    private void loadData() {
        final Call<BuildStatus> buildStatusCall = baseApplication.getFDroidAPI().getBuildStatus();
        binding.progressBar.setVisibility(View.VISIBLE);

        buildStatusCall.enqueue(new Callback<BuildStatus>() {
            @Override
            public void onResponse(@NotNull final Call<BuildStatus> call, @NotNull final Response<BuildStatus> response) {
                final BuildStatus buildStatus;
                if (response.isSuccessful()) {
                    buildStatus = response.body();
                    binding.progressBar.setVisibility(View.GONE);
                    binding.buildStatus.setText(new Date(buildStatus.getEndTimestamp()).toString());
                    baseApplication.getDbAdapter().updateApps(buildStatus.getSuccessfulBuilds());
                } else {
                    buildStatus = new BuildStatus();
                    binding.buildStatus.setText(getString(R.string.update_failed, response.message()));
                }
                final Map<String, App> apps = baseApplication.getDbAdapter().getApps();
                buildStatus.merge(apps);
                adapter = new BuildListAdapter(MainActivity.this, buildStatus);
                binding.buildList.setAdapter(adapter);
            }

            @Override
            public void onFailure(@NotNull final Call<BuildStatus> call, @NotNull final Throwable t) {
                final Map<String, App> apps = baseApplication.getDbAdapter().getApps();
                binding.buildStatus.setText(getString(R.string.update_failed, t.getMessage()));
                final BuildStatus status = new BuildStatus();
                status.merge(apps);
                adapter = new BuildListAdapter(MainActivity.this, status);
                binding.buildList.setAdapter(adapter);
                binding.progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Error loading build status", t);
                Toast.makeText(getBaseContext(), getString(R.string.update_failed, t.getMessage()), Toast.LENGTH_LONG).show();
            }
        });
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
            return true;
        } else if (id == R.id.action_refresh) {
            loadData();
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