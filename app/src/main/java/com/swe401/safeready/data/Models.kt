package com.swe401.safeready.data

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes

/** One disaster lesson (a row of the lessons table) with its safety exercise questions. */
data class DisasterCategory(
    val id: Long,
    val code: String,
    val name: String,
    val emoji: String,
    @ColorRes val colorRes: Int,
    @DrawableRes val illustrationRes: Int,
    val summary: String,
    val before: List<String>,
    val during: List<String>,
    val after: List<String>,
    val videoSearch: String,
    val guideUrl: String,
    val badgeTitle: String,
    val questions: List<Question>
)

/**
 * A multiple choice question (a row of the questions table).
 * ownerId is null for official lesson questions written by an admin,
 * and holds the user's id for the user's own "My Practice" questions.
 */
data class Question(
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val id: Long = 0,
    val lessonId: Long = 0,
    val ownerId: Long? = null
)

/** An item for the emergency Go-Bag checklist (a row of the kit_items table). */
data class KitItem(
    val id: String,
    val name: String,
    val note: String
)

/** An achievement badge shown on the Awards screen. */
data class Badge(
    val id: String,
    val emoji: String,
    val title: String,
    val description: String,
    val unlocked: Boolean
)

/** The three account types. Students and parents use the user page, admins use the admin page. */
enum class Role(val dbValue: String, val label: String) {
    STUDENT("student", "Student"),
    PARENT("parent", "Parent"),
    ADMIN("admin", "Admin");

    companion object {
        fun fromDb(value: String?): Role = entries.firstOrNull { it.dbValue == value } ?: STUDENT
    }
}

/** A registered account (a row of the users table). The password hash is never loaded into the app. */
data class User(
    val id: Long,
    val name: String,
    val email: String,
    val role: Role,
    val school: String,
    val classLevel: String,
    val avatar: String,
    val createdAt: Long
) {
    val isAdmin: Boolean get() = role == Role.ADMIN
}

/** A lesson with its number of official questions, used by the admin's lesson list. */
data class LessonSummary(
    val id: Long,
    val code: String,
    val title: String,
    val emoji: String,
    val summary: String,
    val questionCount: Int
)
