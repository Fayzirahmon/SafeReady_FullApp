package com.swe401.safeready.adapters

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.swe401.safeready.R
import com.swe401.safeready.data.Role
import com.swe401.safeready.data.User
import java.text.DateFormat
import java.util.Date

/** Admin list of registered users with Change role and Delete buttons. */
class UserAdapter(
    private val currentAdminId: Long,
    private val onChangeRole: (User) -> Unit,
    private val onDelete: (User) -> Unit
) : RecyclerView.Adapter<UserAdapter.ViewHolder>() {

    private var users: List<User> = emptyList()
    private val dateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM)

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val avatar: TextView = view.findViewById(R.id.userAvatar)
        val name: TextView = view.findViewById(R.id.userName)
        val email: TextView = view.findViewById(R.id.userEmail)
        val role: TextView = view.findViewById(R.id.userRole)
        val joined: TextView = view.findViewById(R.id.userJoined)
        val roleButton: ImageButton = view.findViewById(R.id.userRoleButton)
        val deleteButton: ImageButton = view.findViewById(R.id.userDeleteButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_user, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val user = users[position]
        val context = holder.itemView.context
        val isMe = user.id == currentAdminId

        holder.avatar.text = user.avatar
        holder.name.text = if (isMe) context.getString(R.string.admin_user_me, user.name) else user.name
        holder.email.text = user.email
        holder.role.text = user.role.label.uppercase()
        val roleColor = when (user.role) {
            Role.ADMIN -> R.color.emergency
            Role.PARENT -> R.color.secondary
            Role.STUDENT -> R.color.primary
        }
        holder.role.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, roleColor))
        holder.joined.text = context.getString(R.string.admin_user_joined, dateFormat.format(Date(user.createdAt)))

        // An admin cannot change their own role or delete their own account
        holder.roleButton.visibility = if (isMe) View.INVISIBLE else View.VISIBLE
        holder.deleteButton.visibility = if (isMe) View.INVISIBLE else View.VISIBLE
        holder.roleButton.setOnClickListener { onChangeRole(user) }
        holder.deleteButton.setOnClickListener { onDelete(user) }
        holder.itemView.contentDescription = "${user.name}, ${user.role.label}, ${user.email}"
    }

    override fun getItemCount(): Int = users.size

    @SuppressLint("NotifyDataSetChanged")
    fun submit(newUsers: List<User>) {
        users = newUsers
        notifyDataSetChanged()
    }
}
