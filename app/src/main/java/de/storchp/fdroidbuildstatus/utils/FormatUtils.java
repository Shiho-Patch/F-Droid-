package de.storchp.fdroidbuildstatus.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FormatUtils {

    public static String formatShortDateTime(final long millis) {
        return new SimpleDateFormat("dd/MM hh:mm", Locale.getDefault()).format(new Date(millis));
    }

}
