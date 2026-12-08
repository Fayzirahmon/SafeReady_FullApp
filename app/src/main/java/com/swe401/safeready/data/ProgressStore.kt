package com.swe401.safeready.data

import android.content.Context

/**
 * Learning progress of the logged-in user. Reads and writes the SQLite database through DatabaseHelper
 * and calculates the preparedness score and badges from it.
 * (Assignment I kept this in SharedPreferences; the Final Project moved it into the database so
 * every account has its own progress.)
 */
class ProgressStore(context: Context) {

    private val db = DatabaseHelper.getInstance(context)
    val userId: Long = Session(context).userId

    /** The logged-in account, or null if nobody is logged in. */
    var user: User? = db.getUser(userId)
        private set

    /** All lessons from the database, with their official questions. */
    val lessons: List<DisasterCategory> by lazy { db.getAllLessons() }

    /** All Go-Bag checklist items from the database. */
    val kitItems: List<KitItem> by lazy { db.getKitItems() }

    private var progress: Map<Long, LessonProgress> = db.getProgress(userId)
    private var packedItems: Set<String> = db.getPackedItemIds(userId)

    // ---------- Profile ----------

    val name: String get() = user?.name.orEmpty()
    val school: String get() = user?.school.orEmpty()
    val form: String get() = user?.classLevel.orEmpty()
    val avatar: String get() = user?.avatar ?: DEFAULT_AVATAR

    /** True once the user has filled in the profile screen after signing up. */
    fun hasProfile(): Boolean = school.isNotBlank()

    fun updateProfile(name: String, school: String, form: String, avatar: String): Boolean {
        val saved = db.updateProfile(userId, name, school, form, avatar)
        user = db.getUser(userId)
        return saved
    }

    // ---------- Exercise scores ----------

    /** Best exercise score for a lesson as a percentage, or -1 if never attempted. */
    fun bestScore(lessonId: Long): Int = progress[lessonId]?.bestScore ?: -1

    /** Saves a new score and keeps only the best one. Returns true if it is a new best. */
    fun saveScore(lessonId: Long, percent: Int): Boolean {
        val isBest = db.saveScore(userId, lessonId, percent)
        progress = db.getProgress(userId)
        return isBest
    }

    // ---------- Lessons ----------

    fun isLessonComplete(lessonId: Long): Boolean = progress[lessonId]?.lessonDone ?: false

    fun setLessonComplete(lessonId: Long) {
        db.setLessonDone(userId, lessonId)
        progress = db.getProgress(userId)
    }

    // ---------- Go-Bag checklist ----------

    fun checkedKitItems(): Set<String> = packedItems

    fun setKitItemChecked(itemId: String, checked: Boolean) {
        db.setItemPacked(userId, itemId, checked)
        packedItems = db.getPackedItemIds(userId)
    }

    // ---------- Score analysis ----------

    /** Lessons that have an exercise (a lesson added by an admin may not have questions yet). */
    fun lessonsWithExercise(): List<DisasterCategory> = lessons.filter { it.questions.isNotEmpty() }

    /** Average of the best exercise scores (unattempted counts as 0). */
    fun quizComponent(): Int =
        ScoreCalculator.quizComponent(lessonsWithExercise().map { bestScore(it.id) })

    /** Percentage of lessons marked as learned. */
    fun lessonComponent(): Int =
        ScoreCalculator.lessonComponent(lessons.count { isLessonComplete(it.id) }, lessons.size)

    /** Percentage of Go-Bag items packed. */
    fun kitComponent(): Int =
        ScoreCalculator.kitComponent(checkedKitItems(), kitItems.map { it.id })

    /** Preparedness score out of 100: 60% exercises, 20% lessons, 20% Go-Bag. */
    fun preparednessScore(): Int =
        ScoreCalculator.preparednessScore(quizComponent(), lessonComponent(), kitComponent())

    // ---------- Badges ----------

    fun badges(): List<Badge> {
        val list = mutableListOf<Badge>()

        list.add(
            Badge(
                "first_lesson", "📘", "First Steps",
                "Learn your first lesson",
                lessons.any { isLessonComplete(it.id) }
            )
        )
        for (lesson in lessonsWithExercise()) {
            list.add(
                Badge(
                    "master_" + lesson.code, lesson.emoji, lesson.badgeTitle,
                    "Score 80% or more in the ${lesson.name} exercise",
                    bestScore(lesson.id) >= MASTERY_SCORE
                )
            )
        }
        list.add(
            Badge(
                "perfect", "💯", "Perfect Score",
                "Get 100% in any exercise",
                lessons.any { bestScore(it.id) == 100 }
            )
        )
        list.add(
            Badge(
                "bookworm", "📚", "Knowledge Seeker",
                "Learn every lesson",
                lessons.isNotEmpty() && lessonComponent() == 100
            )
        )
        list.add(
            Badge(
                "kit", "🎒", "Go-Bag Ready",
                "Pack every item on the checklist",
                kitComponent() == 100
            )
        )
        list.add(
            Badge(
                CHAMPION_ID, "🏆", "Safety Champion",
                "Reach a preparedness score of $CHAMPION_SCORE",
                isSafetyChampion()
            )
        )
        return list
    }

    fun unlockedBadgeIds(): Set<String> = badges().filter { it.unlocked }.map { it.id }.toSet()

    fun isSafetyChampion(): Boolean = preparednessScore() >= CHAMPION_SCORE

    /** Clears learning progress but keeps the account and profile. */
    fun resetProgress() {
        db.resetProgress(userId)
        progress = db.getProgress(userId)
        packedItems = db.getPackedItemIds(userId)
    }

    companion object {
        const val DEFAULT_AVATAR = "🧑‍🎓"
        const val MASTERY_SCORE = 80
        const val CHAMPION_SCORE = 80
        const val CHAMPION_ID = "champion"

        /** Readiness level name for a score, used on the Progress screen. */
        fun levelFor(score: Int): String = when {
            score < 0 -> "Not started"
            score < 40 -> "Beginner"
            score < 60 -> "Aware"
            score < 80 -> "Prepared"
            else -> "Expert"
        }
    }
}
