package de.storchp.fdroidbuildstatus.utils

interface Time {
    companion object {
        const val ONE_HOUR = (1000 * 60 * 60).toLong()
        const val TWO_HOURS = (1000 * 60 * 60 * 2).toLong()
    }
}