package com.ansk98.bottled.ui.introduction

import android.content.Context

internal const val BOTTLED_DATABASE_NAME = "bottled.db"

/** Remembers introduction completion independently of the user's bottles. */
internal class IntroductionCompletion(private val context: Context) {
    private val preferences = context.getSharedPreferences("introduction", Context.MODE_PRIVATE)

    fun isRequired(): Boolean =
        !preferences.getBoolean("completed", false) &&
            !context.getDatabasePath(BOTTLED_DATABASE_NAME).exists()

    fun complete(): Boolean {
        val saved = preferences.edit().putBoolean("completed", true).commit()
        if (!saved) {
            preferences.edit().remove("completed").apply()
        }
        return saved
    }
}
