package de.storchp.fdroidbuildstatus.model;

import de.storchp.fdroidbuildstatus.R;

public enum BuildStatus {
    UNKNOWN(R.drawable.ic_questionmark_outline_24px),
    FAILED(R.drawable.ic_error_outline_24px),
    SUCCESS(R.drawable.ic_check_24px);

    private final int iconRes;

    BuildStatus(final int iconRes) {
        this.iconRes = iconRes;
    }

    public int getIconRes() {
        return iconRes;
    }
}
