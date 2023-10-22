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

object PreferenceUtils {
    private fun getSharedPreferences(context: Context): SharedPreferences {
        return PreferenceManager.getDefaultSharedPreferences(context)
    }

    fun isUpdateCheckEnabled(context: Context): Boolean {
        return getSharedPreferences(context).getBoolean(
            context.getString(R.string.PREF_UPDATE_CHECK),
            true
        )
    }

    fun setUpdateCheckEnabled(context: Context, enabled: Boolean) {
        putBoolean(context, R.string.PREF_UPDATE_CHECK, enabled)
    }

    fun isNotifyFavouritesOnly(context: Context): Boolean {
        return getSharedPreferences(context).getBoolean(
            context.getString(R.string.PREF_NOTIFY_FAVOURITES_ONLY),
            false
        )
    }

    fun isShowFavouritesWithoutBuildStatus(context: Context): Boolean {
        return getSharedPreferences(context).getBoolean(
            context.getString(R.string.PREF_SHOW_UNKNWON_FAVOURITE_BUILDS),
            true
        )
    }

    fun setShowFavouritesWithoutBuildStatus(context: Context, show: Boolean) {
        putBoolean(context, R.string.PREF_SHOW_UNKNWON_FAVOURITE_BUILDS, show)
    }

    fun getBuildCycleFilter(context: Context): BuildCycle {
        return try {
            BuildCycle.valueOf(
                getSharedPreferences(context).getString(
                    context.getString(R.string.PREF_BUILD_CYCLE_FILTER),
                    BuildCycle.NONE.toString()
                )!!
            )
        } catch (ignored: Exception) {
            BuildCycle.NONE
        }
    }

    fun setBuildCycleFilter(context: Context, buildCycle: BuildCycle) {
        putString(context, R.string.PREF_BUILD_CYCLE_FILTER, buildCycle.name)
    }

    fun getMetadataLinkType(context: Context): MetadataLinkType {
        return try {
            MetadataLinkType.valueOf(
                getSharedPreferences(context).getString(
                    context.getString(R.string.PREF_METADATA_LINK_TYPE),
                    MetadataLinkType.ASK.toString()
                )!!
            )
        } catch (ignored: Exception) {
            MetadataLinkType.ASK
        }
    }

    fun setMetadataLinkType(context: Context, metadataLinkType: MetadataLinkType) {
        putString(context, R.string.PREF_METADATA_LINK_TYPE, metadataLinkType.name)
    }

    fun getBuildlogType(context: Context): BuildlogType {
        return try {
            BuildlogType.valueOf(
                getSharedPreferences(context).getString(
                    context.getString(R.string.PREF_BUILDLOG_TYPE),
                    BuildlogType.ASK.toString()
                )!!
            )
        } catch (ignored: Exception) {
            BuildlogType.ASK
        }
    }

    fun setBuildlogType(context: Context, buildlogType: BuildlogType) {
        putString(context, R.string.PREF_BUILDLOG_TYPE, buildlogType.name)
    }

    fun getUpdateInterval(context: Context): Long {
        return try {
            getSharedPreferences(context).getString(
                context.getString(R.string.PREF_UPDATE_INTERVAL),
                Time.TWO_HOURS.toString()
            )!!
                .toLong()
        } catch (ignored: NumberFormatException) {
            Time.TWO_HOURS
        }
    }

    fun getBuildCycleCheck(context: Context): BuildCycle {
        return try {
            BuildCycle.valueOf(
                getSharedPreferences(context).getString(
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
    private fun getDefaultNightMode(context: Context): Int {
        val defaultValue = context.getString(R.string.night_mode_default)
        val value = getSharedPreferences(context).getString(
            context.getString(R.string.night_mode_key),
            defaultValue
        )
        return value!!.toInt()
    }

    fun applyDefaultNightMode(context: Context) {
        applyNightMode(getDefaultNightMode(context))
    }

    fun applyNightMode(nightMode: Int) {
        AppCompatDelegate.setDefaultNightMode(nightMode)
    }

    private fun putBoolean(context: Context, key: Int, value: Boolean) {
        val editor = getSharedPreferences(context).edit()
        editor.putBoolean(context.getString(key), value)
        editor.apply()
    }

    private fun putString(context: Context, key: Int, value: String?) {
        val editor = getSharedPreferences(context).edit()
        if (value == null) {
            editor.remove(context.getString(key))
        } else {
            editor.putString(context.getString(key), value.trim { it <= ' ' })
        }
        editor.apply()
    }

    private fun putLong(context: Context, key: Int, value: Long) {
        val editor = getSharedPreferences(context).edit()
        editor.putLong(context.getString(key), value)
        editor.apply()
    }

    fun getLastUpdateLoaded(context: Context): Long {
        return getSharedPreferences(context).getLong(
            context.getString(R.string.PREF_LAST_UPDATE_LOADED),
            0L
        )
    }

    fun setLastUpdateLoaded(context: Context, lastUpdateLoaded: Long) {
        putLong(context, R.string.PREF_LAST_UPDATE_LOADED, lastUpdateLoaded)
    }

    fun setRepoIndexLoaded(context: Context) {
        putBoolean(context, R.string.PREF_REPO_INDEX_LOADED, true)
    }

    fun isRepoIndexLoaded(context: Context): Boolean {
        return getSharedPreferences(context).getBoolean(
            context.getString(R.string.PREF_REPO_INDEX_LOADED),
            false
        )
    }

    fun getMaxLogLines(context: Context): Int {
        return getSharedPreferences(context)
            .getString(context.getString(R.string.PREF_MAX_LOG_LINES), "1000")!!.toInt()
    }

    fun getStatusFilter(context: Context): StatusFilter {
        return try {
            StatusFilter.valueOf(
                getSharedPreferences(context).getString(
                    context.getString(R.string.PREF_STATUS_FILTER),
                    StatusFilter.NONE.toString()
                )!!
            )
        } catch (ignored: Exception) {
            StatusFilter.NONE
        }
    }

    fun setStatusFilter(context: Context, statusFilter: StatusFilter) {
        putString(context, R.string.PREF_STATUS_FILTER, statusFilter.name)
    }
}