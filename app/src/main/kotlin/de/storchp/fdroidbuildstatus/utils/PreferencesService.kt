package de.storchp.fdroidbuildstatus.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceManager
import de.storchp.fdroidbuildstatus.R
import de.storchp.fdroidbuildstatus.model.BuildCycle
import de.storchp.fdroidbuildstatus.model.BuildlogType
import de.storchp.fdroidbuildstatus.model.MetadataLinkType
import de.storchp.fdroidbuildstatus.model.StatusFilter

class PreferencesService(private val context: Context) {
    private val preferences: SharedPreferences =
        PreferenceManager.getDefaultSharedPreferences(context)

    fun isUpdateCheckEnabled(): Boolean {
        return preferences.getBoolean(
            context.getString(R.string.PREF_UPDATE_CHECK),
            true
        )
    }

    fun setUpdateCheckEnabled(enabled: Boolean) {
        putBoolean(R.string.PREF_UPDATE_CHECK, enabled)
    }

    fun isNotifyFavouritesOnly(): Boolean {
        return preferences.getBoolean(
            context.getString(R.string.PREF_NOTIFY_FAVOURITES_ONLY),
            false
        )
    }

    fun isShowFavouritesWithoutBuildStatus(): Boolean {
        return preferences.getBoolean(
            context.getString(R.string.PREF_SHOW_UNKNWON_FAVOURITE_BUILDS),
            true
        )
    }

    fun setShowFavouritesWithoutBuildStatus(show: Boolean) {
        putBoolean(R.string.PREF_SHOW_UNKNWON_FAVOURITE_BUILDS, show)
    }

    fun getBuildCycleFilter(): BuildCycle {
        return try {
            BuildCycle.valueOf(
                preferences.getString(
                    context.getString(R.string.PREF_BUILD_CYCLE_FILTER),
                    BuildCycle.NONE.toString()
                )!!
            )
        } catch (ignored: Exception) {
            BuildCycle.NONE
        }
    }

    fun setBuildCycleFilter(buildCycle: BuildCycle) {
        putString(R.string.PREF_BUILD_CYCLE_FILTER, buildCycle.name)
    }

    fun getMetadataLinkType(): MetadataLinkType {
        return try {
            MetadataLinkType.valueOf(
                preferences.getString(
                    context.getString(R.string.PREF_METADATA_LINK_TYPE),
                    MetadataLinkType.ASK.toString()
                )!!
            )
        } catch (ignored: Exception) {
            MetadataLinkType.ASK
        }
    }

    fun setMetadataLinkType(metadataLinkType: MetadataLinkType) {
        putString(R.string.PREF_METADATA_LINK_TYPE, metadataLinkType.name)
    }

    fun getBuildlogType(): BuildlogType {
        return try {
            BuildlogType.valueOf(
                preferences.getString(
                    context.getString(R.string.PREF_BUILDLOG_TYPE),
                    BuildlogType.ASK.toString()
                )!!
            )
        } catch (ignored: Exception) {
            BuildlogType.ASK
        }
    }

    fun setBuildlogType(buildlogType: BuildlogType) {
        putString(R.string.PREF_BUILDLOG_TYPE, buildlogType.name)
    }

    fun getUpdateInterval(): Long {
        return try {
            preferences.getString(
                context.getString(R.string.PREF_UPDATE_INTERVAL),
                Time.TWO_HOURS.toString()
            )!!
                .toLong()
        } catch (ignored: NumberFormatException) {
            Time.TWO_HOURS
        }
    }

    fun getBuildCycleCheck(): BuildCycle {
        return try {
            BuildCycle.valueOf(
                preferences.getString(
                    context.getString(R.string.PREF_BUILD_CYCLE_CHECK),
                    BuildCycle.BUILD.toString()
                )!!
            )
        } catch (ignored: Exception) {
            BuildCycle.BUILD
        }
    }

    /**
     * @return [androidx.appcompat.app.AppCompatDelegate].MODE_*
     */
    private fun getDefaultNightMode(): Int {
        val defaultValue = context.getString(R.string.night_mode_default)
        val value = preferences.getString(
            context.getString(R.string.night_mode_key),
            defaultValue
        )
        return value!!.toInt()
    }

    fun applyDefaultNightMode() {
        applyNightMode(getDefaultNightMode())
    }

    fun applyNightMode(nightMode: Int) {
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    private fun putBoolean(key: Int, value: Boolean) {
        val editor = preferences.edit()
        editor.putBoolean(context.getString(key), value)
        editor.apply()
    }

    private fun putString(key: Int, value: String?) {
        val editor = preferences.edit()
        if (value == null) {
            editor.remove(context.getString(key))
        } else {
            editor.putString(context.getString(key), value.trim { it <= ' ' })
        }
        editor.apply()
    }

    private fun putLong(key: Int, value: Long) {
        val editor = preferences.edit()
        editor.putLong(context.getString(key), value)
        editor.apply()
    }

    fun getLastUpdateLoaded(): Long {
        return preferences.getLong(
            context.getString(R.string.PREF_LAST_UPDATE_LOADED),
            0L
        )
    }

    fun setLastUpdateLoadedNow() {
        setLastUpdateLoaded(System.currentTimeMillis())
    }

    fun setLastUpdateLoaded(lastUpdateLoaded: Long) {
        putLong(R.string.PREF_LAST_UPDATE_LOADED, lastUpdateLoaded)
    }

    fun setRepoIndexLoaded() {
        putBoolean(R.string.PREF_REPO_INDEX_LOADED, true)
    }

    fun isRepoIndexLoaded(): Boolean {
        return preferences.getBoolean(
            context.getString(R.string.PREF_REPO_INDEX_LOADED),
            false
        )
    }

    fun getMaxLogLines(): Int {
        return preferences
            .getString(context.getString(R.string.PREF_MAX_LOG_LINES), "1000")!!.toInt()
    }

    fun getStatusFilter(): StatusFilter {
        return try {
            StatusFilter.valueOf(
                preferences.getString(
                    context.getString(R.string.PREF_STATUS_FILTER),
                    StatusFilter.NONE.toString()
                )!!
            )
        } catch (ignored: Exception) {
            StatusFilter.NONE
        }
    }

    fun setStatusFilter(statusFilter: StatusFilter) {
        putString(R.string.PREF_STATUS_FILTER, statusFilter.name)
    }
}