package com.swe401.safeready.data

import android.content.Context

/**
 * Remembers which account is logged in, so the user does not have to log in every time the app opens.
 * Only the user id is kept here (SharedPreferences); all account data lives in the SQLite database.
 */
class Session(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val userId: Long
        get() = prefs.getLong(KEY_USER_ID, NO_USER)

    val isLoggedIn: Boolean
        get() = userId != NO_USER

    fun login(userId: Long) {
        prefs.edit().putLong(KEY_USER_ID, userId).apply()
    }

    fun logout() {
        prefs.edit().remove(KEY_USER_ID).apply()
    }

    companion object {
        private const val PREFS_NAME = "safeready_session"
        private const val KEY_USER_ID = "user_id"
        const val NO_USER = -1L
    }
}
