package de.storchp.fdroidbuildstatus.model

import android.graphics.Color
import de.storchp.fdroidbuildstatus.R

enum class BuildStatus(val iconRes: Int, private val color: Int?) {
    
    UNKNOWN(R.drawable.ic_questionmark_outline_24px, null),

    FAILED(
        R.drawable.ic_error_outline_24px,
        Color.RED
    ),

    SUCCESS(R.drawable.ic_check_24px, Color.GREEN);

    fun getIconColor(defaultColor: Int): Int {
        return color ?: defaultColor
    }
}