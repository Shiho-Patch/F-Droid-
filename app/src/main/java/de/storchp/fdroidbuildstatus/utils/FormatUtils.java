package de.storchp.fdroidbuildstatus.utils;

import android.net.Uri;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FormatUtils {

    public static String formatShortDateTime(long millis) {
        return new SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(new Date(millis));
    }

    public static String formatVersion(String versionCode, String version) {
        return (TextUtils.isEmpty(versionCode) ? "" : versionCode)
                + (TextUtils.isEmpty(version) ? "" : " - " + version);
    }

    @NonNull
    public static String getNameFromSource(String sourceCode) {
        try {
            return Uri.parse(sourceCode).getLastPathSegment();
        } catch (Exception ignored) {
        }
        return "";
    }

}
