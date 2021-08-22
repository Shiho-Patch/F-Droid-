package de.storchp.fdroidbuildstatus.utils;

import android.net.Uri;
import android.text.Html;
import android.text.TextUtils;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FormatUtils {

    public static String formatShortDateTime(final long millis) {
        return new SimpleDateFormat("dd/MM hh:mm", Locale.getDefault()).format(new Date(millis));
    }

    public static String formatVersion(final String versionCode, final String version) {
        return (TextUtils.isEmpty(versionCode) ? "" : versionCode)
                + (TextUtils.isEmpty(version) ? "" : " - " + version);
    }

    public static String getNameFromSource(final String sourceCode) {
        try {
            return Uri.parse(sourceCode).getLastPathSegment();
        } catch (final Exception ignored) {
        }
        return null;
    }

    public static void setHtmlText(final TextView textView, final String text) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
            textView.setText(Html.fromHtml(text, Html.FROM_HTML_MODE_COMPACT));
        } else {
            textView.setText(Html.fromHtml(text));
        }
    }
}
