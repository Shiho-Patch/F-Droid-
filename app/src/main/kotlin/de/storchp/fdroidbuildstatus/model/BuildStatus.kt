package de.storchp.fdroidbuildstatus.model;

import android.graphics.Color;

import de.storchp.fdroidbuildstatus.R;

public enum BuildStatus {
    
    UNKNOWN(R.drawable.ic_questionmark_outline_24px, null),
    FAILED(R.drawable.ic_error_outline_24px, Color.RED),
    SUCCESS(R.drawable.ic_check_24px, Color.GREEN);

    private final int iconRes;
    private final Integer color;

    BuildStatus(int iconRes, Integer color) {
        this.iconRes = iconRes;
        this.color = color;
    }

    public int getIconRes() {
        return iconRes;
    }

    public int getIconColor(int defaultColor) {
        return color != null ? color : defaultColor;
    }

}
