package de.storchp.fdroidbuildstatus.model;

import android.graphics.Color;

import de.storchp.fdroidbuildstatus.R;

public enum BuildStatus {
    UNKNOWN(R.drawable.ic_questionmark_outline_24px, R.string.unknown_build_version, null),
    FAILED(R.drawable.ic_error_outline_24px, R.string.failed_build_version, Color.RED),
    SUCCESS(R.drawable.ic_check_24px, R.string.success_build_version, Color.GREEN);

    private final int iconRes;
    private final int versionPrefixResId;
    private final Integer color;

    BuildStatus(int iconRes, int versionPrefixResId, Integer color) {
        this.iconRes = iconRes;
        this.versionPrefixResId = versionPrefixResId;
        this.color = color;
    }

    public int getIconRes() {
        return iconRes;
    }

    public int getIconColor(int defaultColor) {
        return color != null ? color : defaultColor;
    }

    public int getVersionPrefixResId() {
        return versionPrefixResId;
    }

}
