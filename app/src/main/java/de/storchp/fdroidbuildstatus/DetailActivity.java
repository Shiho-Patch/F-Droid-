package de.storchp.fdroidbuildstatus;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.method.ScrollingMovementMethod;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Map;

import de.storchp.fdroidbuildstatus.databinding.ActivityDetailBinding;
import de.storchp.fdroidbuildstatus.model.App;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.FailedBuildItem;
import de.storchp.fdroidbuildstatus.utils.DrawableUtils;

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

            if (buildItem != null) {
                binding.appName.setText(buildItem.getAppName());
                binding.appPackage.setText(buildItem.getId());
                binding.appVersion.setText(buildItem.getFullVersion(this));
                if (buildItem instanceof FailedBuildItem) {
                    final FailedBuildItem failedBuildItem = (FailedBuildItem) buildItem;
                    binding.appError.setText(getString(R.string.build_error, failedBuildItem.getError()));
                    binding.appError.setMovementMethod(new ScrollingMovementMethod());
                }
                DrawableUtils.setIconWithTint(this, binding.statusIcon, buildItem.getStatus().getIconRes(), binding.appName.getCurrentTextColor());
                DrawableUtils.setIconWithTint(this, binding.favouriteIcon, buildItem.getFavouriteIcon(), binding.appName.getCurrentTextColor());
                DrawableUtils.setIconWithTint(this, binding.buildRunType, buildItem.getBuildRunType().getIconRes(), binding.appName.getCurrentTextColor());
            }
        }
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