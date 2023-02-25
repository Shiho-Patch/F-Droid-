package de.storchp.fdroidbuildstatus.model

import android.graphics.Color
import de.storchp.fdroidbuildstatus.R

enum class BuildStatus(val iconRes: Int, private val color: Int?) {

    MISSING(R.drawable.ic_questionmark_outline_24px, Color.parseColor("#ce822b")),

    FAILED(R.drawable.ic_error_outline_24px, Color.RED),

    SUCCESS(R.drawable.ic_check_24px, Color.parseColor("#00A000"));

    fun getIconColor(defaultColor: Int): Int {
        return color ?: defaultColor
    }
}