package de.storchp.fdroidbuildstatus;

import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import de.storchp.fdroidbuildstatus.databinding.ActivityDetailBinding;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.FailedBuildItem;

public class DetailActivity extends AppCompatActivity {

    private static final String TAG = DetailActivity.class.getSimpleName();

    private ActivityDetailBinding binding;
    private BuildItem buildItem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        final BaseApplication app = (BaseApplication) getApplication();
        final FDroidAPI fDroidAPI = app.getFDroidAPI();

        onNewIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);

        if (intent != null) {
            buildItem = intent.getParcelableExtra(MainActivity.EXTRA_BUILD_ITEM);
            binding.appName.setText(buildItem.getAutoName());
            binding.appPackage.setText(buildItem.getId());
            binding.appVersion.setText(buildItem.getFullVersion());
            if (buildItem instanceof FailedBuildItem) {
                FailedBuildItem failedBuildItem = (FailedBuildItem) buildItem;
                binding.appError.setText(failedBuildItem.getError());
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu_detail, menu);

        Drawable drawable = menu.findItem(R.id.action_open).getIcon();
        drawable = DrawableCompat.wrap(drawable);
        DrawableCompat.setTint(drawable, ContextCompat.getColor(this,R.color.design_default_color_on_primary));
        menu.findItem(R.id.action_open).setIcon(drawable);

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        if (id == R.id.action_open) {
            final Intent detailIntent = new Intent( Intent.ACTION_VIEW, Uri.parse("https://f-droid.org/packages/" + buildItem.getId()));
            startActivity(detailIntent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

}