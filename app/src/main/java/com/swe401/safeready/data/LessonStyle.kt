package com.swe401.safeready.data

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.swe401.safeready.R

/**
 * Colour and picture for a lesson. The six built-in lessons have their own colour and illustration;
 * lessons added later by an admin use the app colour and the general SafeReady illustration.
 */
object LessonStyle {

    @ColorRes
    fun colorFor(code: String): Int = when (code) {
        "flood" -> R.color.cat_flood
        "fire" -> R.color.cat_fire
        "earthquake" -> R.color.cat_earthquake
        "landslide" -> R.color.cat_landslide
        "tsunami" -> R.color.cat_tsunami
        "storm" -> R.color.cat_storm
        else -> R.color.primary
    }

    @DrawableRes
    fun illustrationFor(code: String): Int = when (code) {
        "flood" -> R.drawable.illus_flood
        "fire" -> R.drawable.illus_fire
        "earthquake" -> R.drawable.illus_earthquake
        "landslide" -> R.drawable.illus_landslide
        "tsunami" -> R.drawable.illus_tsunami
        "storm" -> R.drawable.illus_storm
        else -> R.drawable.illus_general
    }

    /** Short name for the bar chart so labels fit under each bar. */
    fun shortLabel(code: String, name: String): String = when (code) {
        "earthquake" -> "Quake"
        "landslide" -> "Slide"
        else -> if (name.length > 7) name.take(6) + "." else name
    }
}
