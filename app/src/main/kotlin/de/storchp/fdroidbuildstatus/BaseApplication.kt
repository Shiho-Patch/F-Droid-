package de.storchp.fdroidbuildstatus

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.os.Build.VERSION
import android.os.Build.VERSION_CODES
import com.google.android.material.color.DynamicColors
import de.storchp.fdroidbuildstatus.adapter.db.DbAdapter
import de.storchp.fdroidbuildstatus.adapter.fdroid.FdroidClient
import de.storchp.fdroidbuildstatus.adapter.gitlab.GitlabClient
import de.storchp.fdroidbuildstatus.monitor.MonitorJobService
import de.storchp.fdroidbuildstatus.utils.ExceptionHandler
import de.storchp.fdroidbuildstatus.utils.NotificationUtils
import de.storchp.fdroidbuildstatus.utils.PreferenceUtils

class BaseApplication : Application() {
    private lateinit var fdroidClient: FdroidClient
    private lateinit var gitlabClient: GitlabClient
    private lateinit var dbAdapter: DbAdapter

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)

        // handle crashes only outside the crash reporter activity/process
        if (!isCrashReportingProcess) {
            Thread.setDefaultUncaughtExceptionHandler(
                Thread.getDefaultUncaughtExceptionHandler()?.let { ExceptionHandler(this, it) }
            )
        }
    }

    private val isCrashReportingProcess: Boolean
        get() {
            var processName: String? = ""
            if (VERSION.SDK_INT < VERSION_CODES.P) {
                // Using the same technique as Application.getProcessName() for older devices
                // Using reflection since ActivityThread is an internal API
                try {
                    @SuppressLint("PrivateApi") val activityThread =
                        Class.forName("android.app.ActivityThread")
                    @SuppressLint("DiscouragedPrivateApi") val getProcessName =
                        activityThread.getDeclaredMethod("currentProcessName")
                    processName = getProcessName.invoke(null) as String
                } catch (ignored: Exception) {
                }
            } else {
                processName = getProcessName()
            }
            return (processName != null) && processName.endsWith(":crash")
        }

    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
        dbAdapter = DbAdapter(this)
        dbAdapter.open()
        fdroidClient = FdroidClient("https://f-droid.org")
        gitlabClient = GitlabClient("https://gitlab.com")
        NotificationUtils.createNotificationChannel(this)
        MonitorJobService.schedule(this)
        PreferenceUtils.applyDefaultNightMode(this)
    }

    fun setLastUpdate() {
        PreferenceUtils.setLastUpdateLoaded(this, System.currentTimeMillis())
    }

    fun getFdroidClient(): FdroidClient {
        return fdroidClient
    }

    fun getDbAdapter(): DbAdapter {
        return dbAdapter
    }

    fun getGitlabClient(): GitlabClient {
        return gitlabClient
    }

    fun getLastUpdate(): Long {
        return PreferenceUtils.getLastUpdateLoaded(this)
    }
}