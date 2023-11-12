package de.storchp.fdroidbuildstatus

import android.app.Application
import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.google.android.material.color.DynamicColors
import dagger.hilt.android.HiltAndroidApp
import de.storchp.fdroidbuildstatus.monitor.MonitorJobService
import de.storchp.fdroidbuildstatus.utils.ExceptionHandler
import de.storchp.fdroidbuildstatus.utils.NotificationUtils
import de.storchp.fdroidbuildstatus.utils.PreferencesService
import javax.inject.Inject

@HiltAndroidApp
class FdroidBuildStatusApplication : Application(), Configuration.Provider {
    @Inject
    lateinit var preferencesService: PreferencesService

    @Inject
    lateinit var hiltWorkerFactory: HiltWorkerFactory

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        ExceptionHandler.attach(this)
    }


    override fun onCreate() {
        super.onCreate()
        DynamicColors.applyToActivitiesIfAvailable(this)
        NotificationUtils.createNotificationChannel(this)
        MonitorJobService.schedule(this, preferencesService)
        preferencesService.applyDefaultNightMode()
    }

    override fun getWorkManagerConfiguration(): Configuration {
        return Configuration.Builder()
            .setWorkerFactory(hiltWorkerFactory)
            .build()
    }

}