package de.storchp.fdroidbuildstatus.utils;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import de.storchp.fdroidbuildstatus.R;
import de.storchp.fdroidbuildstatus.model.BuildLoadType;
import de.storchp.fdroidbuildstatus.model.BuildRunType;
import de.storchp.fdroidbuildstatus.model.BuildlogType;
import de.storchp.fdroidbuildstatus.model.MetadataLinkType;

public class PreferenceUtils {

    private static final String TAG = PreferenceUtils.class.getSimpleName();

    private static SharedPreferences getSharedPreferences(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    public static boolean isUpdateCheckEnabled(Context context) {
        return getSharedPreferences(context).getBoolean(context.getString(R.string.PREF_UPDATE_CHECK), true);
    }

    public static void setUpdateCheckEnabled(Context context, boolean enabled) {
        putBoolean(context, R.string.PREF_UPDATE_CHECK, true);
    }

    public static boolean isNotifyFavouritesOnly(Context context) {
        return getSharedPreferences(context).getBoolean(context.getString(R.string.PREF_NOTIFY_FAVOURITES_ONLY), false);
    }

    public static boolean isShowFavouritesWithoutBuildStatus(Context context) {
        return getSharedPreferences(context).getBoolean(context.getString(R.string.PREF_SHOW_UNKNWON_FAVOURITE_BUILDS), true);
    }

    public static void setShowFavouritesWithoutBuildStatus(Context context, boolean show) {
        putBoolean(context, R.string.PREF_SHOW_UNKNWON_FAVOURITE_BUILDS, show);
    }

    public static boolean isShowSuccessfulBuilds(Context context) {
        return getSharedPreferences(context).getBoolean(context.getString(R.string.PREF_SHOW_SUCCESSFUL_BUILDS), true);
    }

    public static void setShowSuccessfulBuilds(Context context, boolean show) {
        putBoolean(context, R.string.PREF_SHOW_SUCCESSFUL_BUILDS, show);
    }

    public static boolean isShowFailedBuilds(Context context) {
        return getSharedPreferences(context).getBoolean(context.getString(R.string.PREF_SHOW_FAILED_BUILDS), true);
    }

    public static void setShowFailedBuilds(Context context, boolean show) {
        putBoolean(context, R.string.PREF_SHOW_FAILED_BUILDS, show);
    }

    public static boolean isShowMissingBuilds(Context context) {
        return getSharedPreferences(context).getBoolean(context.getString(R.string.PREF_SHOW_MISSING_BUILDS), true);
    }

    public static void setShowMissingBuilds(Context context, boolean show) {
        putBoolean(context, R.string.PREF_SHOW_MISSING_BUILDS, show);
    }

    public static BuildLoadType getBuildLoadType(Context context) {
        try {
            return BuildLoadType.valueOf(getSharedPreferences(context).getString(context.getString(R.string.PREF_LOAD_BUILD_RUN_TYPE), BuildLoadType.MERGED.toString()));
        } catch (Exception ignored) {
            return BuildLoadType.MERGED;
        }
    }

    public static void setBuildLoadType(Context context, BuildLoadType buildLoadType) {
        putString(context, R.string.PREF_LOAD_BUILD_RUN_TYPE, buildLoadType.name());
    }

    public static MetadataLinkType getMetadataLinkType(Context context) {
        try {
            return MetadataLinkType.valueOf(getSharedPreferences(context).getString(context.getString(R.string.PREF_METADATA_LINK_TYPE), MetadataLinkType.ASK.toString()));
        } catch (Exception ignored) {
            return MetadataLinkType.ASK;
        }
    }

    public static void setMetadataLinkType(Context context, MetadataLinkType metadataLinkType) {
        putString(context, R.string.PREF_METADATA_LINK_TYPE, metadataLinkType.name());
    }

    public static BuildlogType getBuildlogType(Context context) {
        try {
            return BuildlogType.valueOf(getSharedPreferences(context).getString(context.getString(R.string.PREF_BUILDLOG_TYPE), BuildlogType.ASK.toString()));
        } catch (Exception ignored) {
            return BuildlogType.ASK;
        }
    }

    public static void setBuildlogType(Context context, BuildlogType buildlogType) {
        putString(context, R.string.PREF_BUILDLOG_TYPE, buildlogType.name());
    }

    public static long getUpdateInterval(Context context) {
        try {
            return Long.parseLong(getSharedPreferences(context).getString(context.getString(R.string.PREF_UPDATE_INTERVAL), String.valueOf(Constants.TIME.TWO_HOURS)));
        } catch (NumberFormatException ignored) {
            return Constants.TIME.TWO_HOURS;
        }
    }

    public static BuildRunType getBuildCheckType(Context context) {
        try {
            return BuildRunType.valueOf(getSharedPreferences(context).getString(context.getString(R.string.PREF_BUILD_RUN_TYPE), BuildRunType.BUILD.toString()));
        } catch (Exception ignored) {
            return BuildRunType.BUILD;
        }
    }

    private static void putBoolean(Context context, int key, boolean value) {
        var editor = getSharedPreferences(context).edit();
        editor.putBoolean(context.getString(key), value);
        editor.apply();
    }

    private static void putString(Context context, int key, String value) {
        var editor = getSharedPreferences(context).edit();
        if (value == null) {
            editor.remove(context.getString(key));
        } else {
            editor.putString(context.getString(key), value.trim());
        }
        editor.apply();
    }

    private static void putLong(Context context, int key, long value) {
        var editor = getSharedPreferences(context).edit();
        editor.putLong(context.getString(key), value);
        editor.apply();
    }

    public static long getLastUpdateLoaded(Context context) {
        return getSharedPreferences(context).getLong(context.getString(R.string.PREF_LAST_UPDATE_LOADED), 0L);
    }

    public static void setLastUpdateLoaded(Context context, long lastUpdateLoaded) {
        putLong(context, R.string.PREF_LAST_UPDATE_LOADED, lastUpdateLoaded);
    }

    public static void setRepoIndexLoaded(Context context) {
        putBoolean(context, R.string.PREF_REPO_INDEX_LOADED, true);
    }

    public static boolean isRepoIndexLoaded(Context context) {
        return getSharedPreferences(context).getBoolean(context.getString(R.string.PREF_REPO_INDEX_LOADED), false);
    }

    public static int getMaxLogLines(Context context) {
        return Integer.parseInt(getSharedPreferences(context).getString(context.getString(R.string.PREF_MAX_LOG_LINES), "1000"));
    }
}
