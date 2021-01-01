package de.storchp.fdroidbuildstatus;

import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.snackbar.Snackbar;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import de.storchp.fdroidbuildstatus.databinding.ActivityMainBinding;
import de.storchp.fdroidbuildstatus.model.BuildItem;
import de.storchp.fdroidbuildstatus.model.BuildStatus;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = MainActivity.class.getSimpleName();
    private static final String BUILD_STATUS_URL = "https://f-droid.org/repo/status/build.json";

    private ActivityMainBinding binding;
    private BuildListAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        new JSONTask().execute();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        // Inflate the menu; this adds items to the action bar if it is present.
        getMenuInflater().inflate(R.menu.menu_scrolling, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // Handle action bar item clicks here. The action bar will
        // automatically handle clicks on the Home/Up button, so long
        // as you specify a parent activity in AndroidManifest.xml.
        int id = item.getItemId();

        //noinspection SimplifiableIfStatement
        if (id == R.id.action_settings) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public class JSONTask extends AsyncTask<Void, String, BuildStatus> {
        private Exception exception;

        private void enableHttpResponseCache() {
            try {
                final long httpCacheSize = 10 * 1024 * 1024; // 10 MiB
                final File httpCacheDir = new File(getCacheDir(), "http");
                Class.forName("android.net.http.HttpResponseCache")
                        .getMethod("install", File.class, long.class)
                        .invoke(null, httpCacheDir, httpCacheSize);
            } catch (final Exception httpResponseCacheNotAvailable) {
                Log.i(TAG, "HTTP response cache is unavailable.");
            }
        }

        protected JSONTask() {
            enableHttpResponseCache();
        }

        @Override
        protected BuildStatus doInBackground(final Void... params) {
            HttpURLConnection connection = null;
            BufferedReader reader = null;
            int count = 0;
            BuildStatus buildStatus = new BuildStatus();

            final List<BuildItem> buildItems = new ArrayList<>(count);
            try {
                final URL url = new URL(BUILD_STATUS_URL);
                connection = (HttpURLConnection) url.openConnection();
                connection.connect();

                final InputStream stream = connection.getInputStream();
                reader = new BufferedReader(new InputStreamReader(stream));
                final StringBuilder buffer = new StringBuilder();
                String line = "";
                while ((line = reader.readLine()) != null) {
                    buffer.append(line);
                }
                final String finalJson = buffer.toString();
                final JSONObject jsonObject = new JSONObject(finalJson);
                long endTimestamp = jsonObject.getLong("endTimestamp");
                buildStatus.setEndTimestamp(new Date(endTimestamp));
                final JSONArray eventList = jsonObject.getJSONArray("successfulBuilds");
                count = eventList.length();
                Log.i(TAG, "Parsed " + count + " builds");

                for (int i = 0; i < eventList.length(); i++) {
                    final JSONObject jsonObj = (JSONObject) eventList.get(i);

                    final BuildItem buildItem = new BuildItem();
                    buildItem.setAppName(jsonObj.getString("AutoName"));
                    buildItem.setId(jsonObj.getString("id"));
                    buildItem.setCurrentVersion(jsonObj.getString("CurrentVersion"));
                    buildItem.setCurrentVersionCode(jsonObj.getString("CurrentVersionCode"));
                    buildItems.add(buildItem);
                }
                buildStatus.setSuccessfullBuilds(buildItems);
            } catch (final Exception e) {
                Log.e(TAG, "Error refreshing buildItems", e);
                exception = e;
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
                try {
                    if (reader != null) {
                        reader.close();
                    }
                } catch (final IOException e) {
                    Log.e(TAG, "Cannot close reader", e);
                }
            }
            return buildStatus;
        }

        @Override
        protected void onPostExecute(final BuildStatus buildStatus) {
            if (MainActivity.this.isDestroyed()) {
                return;
            }

            binding.progressBar.setVisibility(View.GONE);
            if (exception != null) {
                Toast.makeText(getBaseContext(), getString(R.string.update_failed) + exception.getMessage(), Toast.LENGTH_LONG).show();
            } else {
                adapter = new BuildListAdapter(MainActivity.this, buildStatus.getSuccessfullBuilds());
                binding.buildList.setAdapter(adapter);
                binding.buildStatus.setText(buildStatus.getEndTimestamp().toString());
            }
        }

        @Override
        protected void onPreExecute() {
            binding.progressBar.setVisibility(View.VISIBLE);
        }

    }
}