package de.storchp.fdroidbuildstatus;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.jetbrains.annotations.NotNull;

import java.util.Date;

import de.storchp.fdroidbuildstatus.databinding.ActivityMainBinding;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.BuildStatus;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = MainActivity.class.getSimpleName();

    private ActivityMainBinding binding;
    private BuildListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        final BaseApplication app = (BaseApplication) getApplication();
        final FDroidAPI fDroidAPI = app.getFDroidAPI();
        final Call<BuildStatus> buildStatusCall = fDroidAPI.getBuildStatus();
        binding.progressBar.setVisibility(View.VISIBLE);
        buildStatusCall.enqueue(new Callback<BuildStatus>() {
            @Override
            public void onResponse(@NotNull final Call<BuildStatus> call, @NotNull final Response<BuildStatus> response) {
                if (response.isSuccessful()) {
                    BuildStatus buildStatus = response.body();
                    binding.progressBar.setVisibility(View.GONE);
                    adapter = new BuildListAdapter(MainActivity.this, buildStatus.getAllBuilds());
                    binding.buildList.setAdapter(adapter);
                    binding.buildStatus.setText(new Date(buildStatus.getEndTimestamp()).toString());
                }
            }

            @Override
            public void onFailure(@NotNull final Call<BuildStatus> call, @NotNull final Throwable t) {
                binding.progressBar.setVisibility(View.GONE);
                Log.e(TAG, "Error loading build status", t);
                Toast.makeText(getBaseContext(), getString(R.string.update_failed) + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        binding.buildList.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                final BuildItem item = adapter.getItem(position);
                final Intent detailIntent = new Intent( Intent.ACTION_VIEW, Uri.parse("https://f-droid.org/packages/" + item.getId()));
                startActivity(detailIntent);
            }
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu_scrolling, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        if (id == R.id.action_settings) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

}