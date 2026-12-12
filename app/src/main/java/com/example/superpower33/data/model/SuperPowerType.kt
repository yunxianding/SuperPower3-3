package com.example.superpower33.data.model

import androidx.annotation.StringRes
import com.example.superpower33.R

enum class SuperPowerType(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val dailyLimitSeconds: Int = 3 * 60 * 60
) {
    SUPER_FOCUSED(
        id = "super_focused",
        titleRes = R.string.power_focused,
        descriptionRes = R.string.power_focused_desc
    ),
    SUPER_CONFIDENT(
        id = "super_confident",
        titleRes = R.string.power_confident,
        descriptionRes = R.string.power_confident_desc
    ),
    SUPER_FUN(
        id = "super_fun",
        titleRes = R.string.power_fun,
        descriptionRes = R.string.power_fun_desc
    );

    companion object {
        fun fromId(id: String): SuperPowerType {
            return entries.firstOrNull { it.id == id } ?: SUPER_FOCUSED
        }
    }
}