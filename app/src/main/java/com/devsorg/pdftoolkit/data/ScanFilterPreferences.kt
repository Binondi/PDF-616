package com.devsorg.pdftoolkit.data

import android.content.Context

class ScanFilterPreferences(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadDefaultFilter(): ScanFilter {
        val raw = prefs.getString(KEY_DEFAULT_FILTER, ScanFilter.ENHANCE.name)
        return ScanFilter.entries.firstOrNull { it.name == raw } ?: ScanFilter.ENHANCE
    }

    fun saveDefaultFilter(filter: ScanFilter) {
        prefs.edit().putString(KEY_DEFAULT_FILTER, filter.name).commit()
    }

    fun loadAdjustments(filter: ScanFilter): ScanFilterAdjustments {
        val defaults = ScanFilterAdjustments.defaultsFor(filter)
        val prefix = filter.name
        return ScanFilterAdjustments(
            brightness = prefs.getFloat("${prefix}_brightness", defaults.brightness)
                .coerceIn(-0.35f, 0.35f),
            contrast = prefs.getFloat("${prefix}_contrast", defaults.contrast)
                .coerceIn(0.65f, 1.65f),
            sharpness = prefs.getFloat("${prefix}_sharpness", defaults.sharpness)
                .coerceIn(0f, 1.2f),
            cleanLevel = prefs.getFloat("${prefix}_clean_level", defaults.cleanLevel)
                .coerceIn(0f, 1f)
        )
    }

    fun saveAdjustments(filter: ScanFilter, adjustments: ScanFilterAdjustments) {
        val prefix = filter.name
        prefs.edit()
            .putFloat("${prefix}_brightness", adjustments.brightness)
            .putFloat("${prefix}_contrast", adjustments.contrast)
            .putFloat("${prefix}_sharpness", adjustments.sharpness)
            .putFloat("${prefix}_clean_level", adjustments.cleanLevel)
            .commit()
    }

    fun resetAdjustments(filter: ScanFilter): ScanFilterAdjustments {
        val defaults = ScanFilterAdjustments.defaultsFor(filter)
        saveAdjustments(filter, defaults)
        return defaults
    }

    private companion object {
        const val PREFS_NAME = "scan_filter_prefs"
        const val KEY_DEFAULT_FILTER = "default_filter"
    }
}

