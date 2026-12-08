package com.swe401.safeready.ui.admin

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.TextView
import androidx.annotation.IdRes
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.transition.MaterialFadeThrough
import com.swe401.safeready.R
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.Role
import com.swe401.safeready.ui.AuthRouter
import com.swe401.safeready.ui.Motion

/**
 * Admin page: summary numbers at the top and two tabs (fragments) at the bottom:
 *  Users   - list all users, change a user's role, delete a user
 *  Lessons - list all lessons, add, update and delete lessons and their exercise questions
 */
class AdminActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView
    private lateinit var databaseHelper: DatabaseHelper

    /** Id of the logged-in admin, used so an admin cannot delete or demote themselves. */
    var adminId: Long = -1
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val admin = AuthRouter.requireUser(this, adminOnly = true) ?: return
        adminId = admin.id
        setContentView(R.layout.activity_admin)
        databaseHelper = DatabaseHelper.getInstance(this)

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.title = getString(R.string.admin_title)
        supportActionBar?.subtitle = getString(R.string.account_subtitle, admin.name, admin.role.label)

        bottomNav = findViewById(R.id.adminBottomNav)
        bottomNav.setOnItemSelectedListener { item ->
            Motion.hapticTick(bottomNav)
            showSection(item.itemId)
            true
        }
        if (savedInstanceState == null) showSection(R.id.nav_admin_users)
    }

    override fun onResume() {
        super.onResume()
        // Stop here if the account was deleted or is no longer an admin
        if (AuthRouter.requireUser(this, adminOnly = true) == null) return
        refreshStats()
    }

    private fun showSection(@IdRes itemId: Int) {
        val fragment: Fragment = when (itemId) {
            R.id.nav_admin_lessons -> AdminLessonsFragment()
            else -> AdminUsersFragment()
        }
        fragment.enterTransition = MaterialFadeThrough()
        fragment.exitTransition = MaterialFadeThrough()
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .replace(R.id.adminFragmentContainer, fragment)
            .commit()
    }

    /** Re-reads the summary numbers. Fragments call this after adding or deleting something. */
    fun refreshStats() {
        Motion.countUp(findViewById(R.id.statUsers), databaseHelper.countUsers())
        Motion.countUp(findViewById(R.id.statAdmins), databaseHelper.countUsers(Role.ADMIN))
        Motion.countUp(findViewById(R.id.statLessons), databaseHelper.countLessons())
    }

    // ---------- App bar options menu ----------

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_admin, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_admin_logout -> {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.logout_title)
                    .setMessage(R.string.logout_message)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.menu_logout) { _, _ -> AuthRouter.logout(this) }
                    .show()
                true
            }
            R.id.action_admin_about -> {
                MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.about_title)
                    .setMessage(R.string.about_message)
                    .setPositiveButton(R.string.ok, null)
                    .show()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
