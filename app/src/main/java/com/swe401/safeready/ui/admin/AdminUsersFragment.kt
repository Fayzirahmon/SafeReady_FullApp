package com.swe401.safeready.ui.admin

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.swe401.safeready.R
import com.swe401.safeready.adapters.UserAdapter
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.Role
import com.swe401.safeready.data.User

/** Admin: list of all registered users, with Update (change role) and Delete. */
class AdminUsersFragment : Fragment(R.layout.fragment_admin_users) {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var adapter: UserAdapter
    private lateinit var filterGroup: ChipGroup

    private val adminActivity: AdminActivity? get() = activity as? AdminActivity

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        databaseHelper = DatabaseHelper.getInstance(requireContext())

        adapter = UserAdapter(
            currentAdminId = adminActivity?.adminId ?: -1L,
            onChangeRole = { user -> showRoleDialog(user) },
            onDelete = { user -> confirmDelete(user) }
        )
        val list = view.findViewById<RecyclerView>(R.id.userList)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter

        // Filter chips: All / Students / Parents / Admins
        filterGroup = view.findViewById(R.id.roleFilterGroup)
        filterGroup.setOnCheckedStateChangeListener { _, _ -> loadUsers() }
    }

    override fun onResume() {
        super.onResume()
        loadUsers()
    }

    /** List service: read users from the database and apply the chosen filter. */
    private fun loadUsers() {
        val view = view ?: return
        val filter = when (filterGroup.checkedChipId) {
            R.id.filterStudents -> Role.STUDENT
            R.id.filterParents -> Role.PARENT
            R.id.filterAdmins -> Role.ADMIN
            else -> null
        }
        val users = databaseHelper.getAllUsers().filter { filter == null || it.role == filter }
        adapter.submit(users)
        view.findViewById<View>(R.id.userEmpty).visibility = if (users.isEmpty()) View.VISIBLE else View.GONE
    }

    /** Update service: choose a new role for the user. */
    private fun showRoleDialog(user: User) {
        val roles = Role.entries
        var chosen = roles.indexOf(user.role)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.admin_role_dialog_title, user.name))
            .setSingleChoiceItems(roles.map { it.label }.toTypedArray(), chosen) { _, which -> chosen = which }
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.save) { _, _ ->
                val newRole = roles[chosen]
                when {
                    newRole == user.role -> Unit
                    // Keep at least one admin so the app can always be managed
                    user.role == Role.ADMIN && databaseHelper.countUsers(Role.ADMIN) <= 1 ->
                        toast(R.string.admin_last_admin)
                    databaseHelper.updateUserRole(user.id, newRole) -> {
                        Toast.makeText(
                            requireContext(), getString(R.string.admin_role_changed, user.name, newRole.label),
                            Toast.LENGTH_SHORT
                        ).show()
                        loadUsers()
                        adminActivity?.refreshStats()
                    }
                    else -> toast(R.string.save_failed)
                }
            }
            .show()
    }

    /** Delete service, with a confirmation dialog first. */
    private fun confirmDelete(user: User) {
        if (user.role == Role.ADMIN && databaseHelper.countUsers(Role.ADMIN) <= 1) {
            toast(R.string.admin_last_admin)
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.admin_delete_user_title, user.name))
            .setMessage(getString(R.string.admin_delete_user_message, user.email))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                if (databaseHelper.deleteUser(user.id)) {
                    Toast.makeText(requireContext(), getString(R.string.admin_user_deleted, user.name), Toast.LENGTH_SHORT).show()
                    loadUsers()
                    adminActivity?.refreshStats()
                } else {
                    toast(R.string.save_failed)
                }
            }
            .show()
    }

    private fun toast(messageRes: Int) = Toast.makeText(requireContext(), messageRes, Toast.LENGTH_SHORT).show()
}
