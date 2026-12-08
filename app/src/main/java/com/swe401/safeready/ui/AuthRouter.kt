package com.swe401.safeready.ui

import android.app.Activity
import android.content.Intent
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.Session
import com.swe401.safeready.data.User
import com.swe401.safeready.ui.admin.AdminActivity

/** Decides which screen a user sees after login, and protects screens by role. */
object AuthRouter {

    /** Explicit intent to the right home screen for the user's role. */
    fun homeIntent(activity: Activity, user: User): Intent {
        val intent = when {
            user.isAdmin -> Intent(activity, AdminActivity::class.java)
            user.school.isBlank() -> Intent(activity, ProfileActivity::class.java)
                .putExtra(ProfileActivity.EXTRA_FIRST_RUN, true)
            else -> Intent(activity, MainActivity::class.java)
        }
        // Clear the back stack so Back does not return to the login screen
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }

    /** Saves the session and opens the user's home screen. */
    fun loginAndOpenHome(activity: Activity, user: User) {
        Session(activity).login(user.id)
        activity.startActivity(homeIntent(activity, user))
        activity.finish()
    }

    /** Ends the session and returns to the login screen. */
    fun logout(activity: Activity) {
        Session(activity).logout()
        activity.startActivity(
            Intent(activity, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        activity.finish()
    }

    /**
     * Returns the logged-in user if they may open this screen. Otherwise sends them to the login screen
     * (not logged in or account deleted) or their own home screen (wrong role) and returns null.
     */
    fun requireUser(activity: Activity, adminOnly: Boolean): User? {
        val session = Session(activity)
        val user = if (session.isLoggedIn) DatabaseHelper.getInstance(activity).getUser(session.userId) else null
        if (user == null) {
            logout(activity)
            return null
        }
        if (user.isAdmin != adminOnly) {
            activity.startActivity(homeIntent(activity, user))
            activity.finish()
            return null
        }
        return user
    }
}
