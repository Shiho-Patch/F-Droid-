package de.storchp.fdroidbuildstatus.utils;

import java.text.DateFormat;
import java.util.Date;

public class FormatUtils {

    public static String formatShortDateTime(final long millis) {
        return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(millis));
    }

}
