package de.storchp.fdroidbuildstatus

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.gson.GsonBuilder
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import de.storchp.fdroidbuildstatus.adapter.db.DbAdapter
import de.storchp.fdroidbuildstatus.adapter.fdroid.FdroidClient
import de.storchp.fdroidbuildstatus.adapter.fdroid.Index
import de.storchp.fdroidbuildstatus.utils.PreferencesService
import java.io.InputStreamReader
import java.util.jar.JarEntry
import java.util.jar.JarInputStream


@HiltWorker
class DownloadFdroidIndexWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val preferencesService: PreferencesService,
    private val dbAdapter: DbAdapter,
    private val fdroidClient: FdroidClient,
) : CoroutineWorker(context, workerParams) {

    companion object {
        private val TAG = DownloadFdroidIndexWorker::class.java.simpleName
        private const val DATA_FILE_NAME = "index-v1.json"
    }

    /**
     * Execute the worker
     */
    override suspend fun doWork(): Result {
        val response = fdroidClient.getIndex()
        response.body().use { body ->
            if (response.isSuccessful && body != null) {
                try {
                    JarInputStream(body.byteStream(), true).use { jarFile ->
                        var indexEntry: JarEntry? = null
                        var entry = jarFile.nextJarEntry
                        do {
                            if (entry!!.name == DATA_FILE_NAME) {
                                indexEntry = entry
                            } else {
                                entry = jarFile.nextJarEntry
                            }
                        } while (indexEntry == null && entry != null)
                        val index = GsonBuilder().create()
                            .fromJson(InputStreamReader(jarFile), Index::class.java)
                        dbAdapter.updateApps(index!!.apps)
                        preferencesService.setRepoIndexLoaded()
                        return Result.success(workDataOf("appsLoaded" to index.apps.size))
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error loading repo index: " + response.message(), e)
                    return Result.failure(workDataOf("errorMessage" to response.message()))
                }
            } else {
                Log.e(TAG, "Error loading repo index: " + response.message())
                return Result.failure(workDataOf("errorMessage" to response.message()))
            }
        }
    }

}
