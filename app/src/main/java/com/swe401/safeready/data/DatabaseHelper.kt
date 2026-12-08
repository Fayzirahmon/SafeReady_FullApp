package com.swe401.safeready.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * SQLite database for SafeReady (SWE401 lecture notes, Topic SQLite).
 *
 * Six tables:
 *  users          - registered accounts and their role (student, parent or admin)
 *  lessons        - disaster lessons that the admin can add, update and delete
 *  questions      - exercise questions; owner_id is NULL for official lesson questions
 *                   and holds a user id for that user's own "My Practice" questions
 *  progress       - best exercise score and "lesson learned" flag per user per lesson
 *  kit_items      - items on the Go-Bag checklist
 *  user_kit_items - which Go-Bag items each user has packed (links users and kit_items)
 */
class DatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    // =====================================================================
    // Creating the database
    // =====================================================================

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        // SQLite ignores FOREIGN KEY rules unless they are switched on for each connection
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE $TABLE_USERS (" +
                    "$COL_USER_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_NAME TEXT NOT NULL, " +
                    "$COL_EMAIL TEXT NOT NULL UNIQUE, " +
                    "$COL_PASSWORD TEXT NOT NULL, " +
                    "$COL_ROLE TEXT NOT NULL DEFAULT 'student' CHECK ($COL_ROLE IN ('student', 'parent', 'admin')), " +
                    "$COL_SCHOOL TEXT NOT NULL DEFAULT '', " +
                    "$COL_CLASS_LEVEL TEXT NOT NULL DEFAULT '', " +
                    "$COL_AVATAR TEXT NOT NULL DEFAULT '', " +
                    "$COL_CREATED_AT INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE $TABLE_LESSONS (" +
                    "$COL_LESSON_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_CODE TEXT NOT NULL UNIQUE, " +
                    "$COL_TITLE TEXT NOT NULL, " +
                    "$COL_EMOJI TEXT NOT NULL, " +
                    "$COL_SUMMARY TEXT NOT NULL, " +
                    "$COL_BEFORE TEXT NOT NULL, " +
                    "$COL_DURING TEXT NOT NULL, " +
                    "$COL_AFTER TEXT NOT NULL, " +
                    "$COL_VIDEO TEXT NOT NULL DEFAULT '', " +
                    "$COL_GUIDE TEXT NOT NULL DEFAULT '', " +
                    "$COL_BADGE TEXT NOT NULL, " +
                    "$COL_CREATED_BY INTEGER REFERENCES $TABLE_USERS($COL_USER_ID) ON DELETE SET NULL, " +
                    "$COL_UPDATED_AT INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE $TABLE_QUESTIONS (" +
                    "$COL_QUESTION_ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "$COL_LESSON_ID INTEGER NOT NULL REFERENCES $TABLE_LESSONS($COL_LESSON_ID) ON DELETE CASCADE, " +
                    "$COL_OWNER_ID INTEGER REFERENCES $TABLE_USERS($COL_USER_ID) ON DELETE CASCADE, " +
                    "$COL_TEXT TEXT NOT NULL, " +
                    "$COL_OPTION_A TEXT NOT NULL, " +
                    "$COL_OPTION_B TEXT NOT NULL, " +
                    "$COL_OPTION_C TEXT NOT NULL, " +
                    "$COL_OPTION_D TEXT NOT NULL, " +
                    "$COL_CORRECT INTEGER NOT NULL CHECK ($COL_CORRECT BETWEEN 0 AND 3), " +
                    "$COL_EXPLANATION TEXT NOT NULL DEFAULT '', " +
                    "$COL_CREATED_AT INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE $TABLE_PROGRESS (" +
                    "$COL_USER_ID INTEGER NOT NULL REFERENCES $TABLE_USERS($COL_USER_ID) ON DELETE CASCADE, " +
                    "$COL_LESSON_ID INTEGER NOT NULL REFERENCES $TABLE_LESSONS($COL_LESSON_ID) ON DELETE CASCADE, " +
                    "$COL_BEST_SCORE INTEGER NOT NULL DEFAULT -1, " +
                    "$COL_LESSON_DONE INTEGER NOT NULL DEFAULT 0, " +
                    "$COL_UPDATED_AT INTEGER NOT NULL, " +
                    "PRIMARY KEY ($COL_USER_ID, $COL_LESSON_ID))"
        )
        db.execSQL(
            "CREATE TABLE $TABLE_KIT (" +
                    "$COL_ITEM_ID TEXT PRIMARY KEY, " +
                    "$COL_ITEM_NAME TEXT NOT NULL, " +
                    "$COL_ITEM_NOTE TEXT NOT NULL DEFAULT '', " +
                    "$COL_SORT_ORDER INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE $TABLE_USER_KIT (" +
                    "$COL_USER_ID INTEGER NOT NULL REFERENCES $TABLE_USERS($COL_USER_ID) ON DELETE CASCADE, " +
                    "$COL_ITEM_ID TEXT NOT NULL REFERENCES $TABLE_KIT($COL_ITEM_ID) ON DELETE CASCADE, " +
                    "$COL_PACKED_AT INTEGER NOT NULL, " +
                    "PRIMARY KEY ($COL_USER_ID, $COL_ITEM_ID))"
        )
        // Speeds up "questions of this lesson" and "my practice questions" lookups
        db.execSQL("CREATE INDEX idx_questions_lesson ON $TABLE_QUESTIONS($COL_LESSON_ID)")
        db.execSQL("CREATE INDEX idx_questions_owner ON $TABLE_QUESTIONS($COL_OWNER_ID)")

        seed(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Simple strategy for a coursework app: rebuild the tables
        for (table in listOf(TABLE_USER_KIT, TABLE_KIT, TABLE_PROGRESS, TABLE_QUESTIONS, TABLE_LESSONS, TABLE_USERS)) {
            db.execSQL("DROP TABLE IF EXISTS $table")
        }
        onCreate(db)
    }

    /** First-run data: a default admin, a demo student, the six lessons with their questions and the Go-Bag items. */
    private fun seed(db: SQLiteDatabase) {
        db.beginTransaction()
        try {
            val adminId = db.insert(TABLE_USERS, null, userValues(
                "SafeReady Admin", DEFAULT_ADMIN_EMAIL, DEFAULT_ADMIN_PASSWORD, Role.ADMIN
            ).apply { put(COL_AVATAR, "🧑‍💼") })
            db.insert(TABLE_USERS, null, userValues(
                "Demo Student", DEMO_STUDENT_EMAIL, DEMO_STUDENT_PASSWORD, Role.STUDENT
            ).apply {
                put(COL_SCHOOL, "SMK Demo")
                put(COL_CLASS_LEVEL, "Form 4")
                put(COL_AVATAR, ProgressStore.DEFAULT_AVATAR)
            })

            for (lesson in ContentRepository.seedLessons) {
                val values = lessonValues(
                    LessonInput(
                        lesson.name, lesson.emoji, lesson.summary, lesson.before, lesson.during, lesson.after,
                        lesson.videoSearch, lesson.guideUrl, lesson.badgeTitle
                    )
                ).apply {
                    put(COL_CODE, lesson.code)
                    put(COL_CREATED_BY, adminId)
                }
                val lessonId = db.insert(TABLE_LESSONS, null, values)
                for (question in lesson.questions) {
                    db.insert(TABLE_QUESTIONS, null, questionValues(question.copy(lessonId = lessonId, ownerId = null))
                        .apply { put(COL_CREATED_AT, System.currentTimeMillis()) })
                }
            }

            ContentRepository.seedKitItems.forEachIndexed { index, item ->
                db.insert(TABLE_KIT, null, ContentValues().apply {
                    put(COL_ITEM_ID, item.id)
                    put(COL_ITEM_NAME, item.name)
                    put(COL_ITEM_NOTE, item.note)
                    put(COL_SORT_ORDER, index)
                })
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // =====================================================================
    // Users (signup, login, admin user management)
    // =====================================================================

    private fun userValues(name: String, email: String, password: String, role: Role) = ContentValues().apply {
        put(COL_NAME, name.trim())
        put(COL_EMAIL, normaliseEmail(email))
        put(COL_PASSWORD, PasswordHasher.hash(password))
        put(COL_ROLE, role.dbValue)
        put(COL_CREATED_AT, System.currentTimeMillis())
    }

    /** Signup. Returns the new user id, or -1 if the email is already registered. */
    fun insertUser(name: String, email: String, password: String, role: Role): Long {
        if (emailExists(email)) return -1
        return writableDatabase.insert(TABLE_USERS, null, userValues(name, email, password, role))
    }

    fun emailExists(email: String): Boolean {
        val cursor = readableDatabase.query(
            TABLE_USERS, arrayOf(COL_USER_ID), "$COL_EMAIL = ?", arrayOf(normaliseEmail(email)),
            null, null, null
        )
        val exists = cursor.count > 0
        cursor.close()
        return exists
    }

    /** Login. Returns the user when the email and password match, otherwise null. */
    fun login(email: String, password: String): User? {
        val cursor = readableDatabase.query(
            TABLE_USERS, null, "$COL_EMAIL = ?", arrayOf(normaliseEmail(email)), null, null, null
        )
        var user: User? = null
        if (cursor.moveToFirst()) {
            val storedHash = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD))
            if (PasswordHasher.verify(password, storedHash)) user = cursor.toUser()
        }
        cursor.close()
        return user
    }

    fun getUser(userId: Long): User? {
        val cursor = readableDatabase.query(
            TABLE_USERS, null, "$COL_USER_ID = ?", arrayOf(userId.toString()), null, null, null
        )
        val user = if (cursor.moveToFirst()) cursor.toUser() else null
        cursor.close()
        return user
    }

    /** All registered users, admins first, then by name. */
    fun getAllUsers(): List<User> {
        val cursor = readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_USERS ORDER BY ($COL_ROLE = 'admin') DESC, $COL_NAME COLLATE NOCASE", null
        )
        val users = mutableListOf<User>()
        while (cursor.moveToNext()) users.add(cursor.toUser())
        cursor.close()
        return users
    }

    fun updateProfile(userId: Long, name: String, school: String, classLevel: String, avatar: String): Boolean {
        val values = ContentValues().apply {
            put(COL_NAME, name.trim())
            put(COL_SCHOOL, school.trim())
            put(COL_CLASS_LEVEL, classLevel)
            put(COL_AVATAR, avatar)
        }
        return writableDatabase.update(TABLE_USERS, values, "$COL_USER_ID = ?", arrayOf(userId.toString())) > 0
    }

    /** Admin: change a user's role. */
    fun updateUserRole(userId: Long, role: Role): Boolean {
        val values = ContentValues().apply { put(COL_ROLE, role.dbValue) }
        return writableDatabase.update(TABLE_USERS, values, "$COL_USER_ID = ?", arrayOf(userId.toString())) > 0
    }

    /** Admin: delete a user. Their progress, packed items and practice questions are removed by ON DELETE CASCADE. */
    fun deleteUser(userId: Long): Boolean =
        writableDatabase.delete(TABLE_USERS, "$COL_USER_ID = ?", arrayOf(userId.toString())) > 0

    fun countUsers(role: Role? = null): Int {
        val sql = if (role == null) "SELECT COUNT(*) FROM $TABLE_USERS"
        else "SELECT COUNT(*) FROM $TABLE_USERS WHERE $COL_ROLE = ?"
        val args = if (role == null) null else arrayOf(role.dbValue)
        return countQuery(sql, args)
    }

    private fun Cursor.toUser() = User(
        id = getLong(getColumnIndexOrThrow(COL_USER_ID)),
        name = getString(getColumnIndexOrThrow(COL_NAME)),
        email = getString(getColumnIndexOrThrow(COL_EMAIL)),
        role = Role.fromDb(getString(getColumnIndexOrThrow(COL_ROLE))),
        school = getString(getColumnIndexOrThrow(COL_SCHOOL)),
        classLevel = getString(getColumnIndexOrThrow(COL_CLASS_LEVEL)),
        avatar = getString(getColumnIndexOrThrow(COL_AVATAR)).ifBlank { ProgressStore.DEFAULT_AVATAR },
        createdAt = getLong(getColumnIndexOrThrow(COL_CREATED_AT))
    )

    // =====================================================================
    // Lessons (user: list; admin: add, update, delete)
    // =====================================================================

    private fun lessonValues(input: LessonInput) = ContentValues().apply {
        put(COL_TITLE, input.title.trim())
        put(COL_EMOJI, input.emoji.trim())
        put(COL_SUMMARY, input.summary.trim())
        put(COL_BEFORE, joinTips(input.before))
        put(COL_DURING, joinTips(input.during))
        put(COL_AFTER, joinTips(input.after))
        put(COL_VIDEO, input.videoSearch.trim())
        put(COL_GUIDE, input.guideUrl.trim())
        put(COL_BADGE, input.badgeTitle.trim())
        put(COL_UPDATED_AT, System.currentTimeMillis())
    }

    /** All lessons with their official exercise questions, in the order they were added. */
    fun getAllLessons(): List<DisasterCategory> {
        val cursor = readableDatabase.query(TABLE_LESSONS, null, null, null, null, null, COL_LESSON_ID)
        val lessons = mutableListOf<DisasterCategory>()
        while (cursor.moveToNext()) lessons.add(cursor.toLesson())
        cursor.close()
        return lessons
    }

    fun getLesson(lessonId: Long): DisasterCategory? {
        val cursor = readableDatabase.query(
            TABLE_LESSONS, null, "$COL_LESSON_ID = ?", arrayOf(lessonId.toString()), null, null, null
        )
        val lesson = if (cursor.moveToFirst()) cursor.toLesson() else null
        cursor.close()
        return lesson
    }

    /** Lessons with their number of official questions, for the admin's lesson list. */
    fun getLessonSummaries(): List<LessonSummary> {
        val cursor = readableDatabase.rawQuery(
            "SELECT l.$COL_LESSON_ID, l.$COL_CODE, l.$COL_TITLE, l.$COL_EMOJI, l.$COL_SUMMARY, " +
                    "COUNT(q.$COL_QUESTION_ID) AS question_count " +
                    "FROM $TABLE_LESSONS l LEFT JOIN $TABLE_QUESTIONS q " +
                    "ON q.$COL_LESSON_ID = l.$COL_LESSON_ID AND q.$COL_OWNER_ID IS NULL " +
                    "GROUP BY l.$COL_LESSON_ID ORDER BY l.$COL_LESSON_ID", null
        )
        val list = mutableListOf<LessonSummary>()
        while (cursor.moveToNext()) {
            list.add(
                LessonSummary(
                    id = cursor.getLong(0),
                    code = cursor.getString(1),
                    title = cursor.getString(2),
                    emoji = cursor.getString(3),
                    summary = cursor.getString(4),
                    questionCount = cursor.getInt(5)
                )
            )
        }
        cursor.close()
        return list
    }

    /** Admin: add a new lesson. Returns the new lesson id, or -1 on failure. */
    fun insertLesson(input: LessonInput, adminId: Long): Long {
        val values = lessonValues(input).apply {
            put(COL_CODE, "lesson_" + System.currentTimeMillis())
            put(COL_CREATED_BY, adminId)
        }
        return writableDatabase.insert(TABLE_LESSONS, null, values)
    }

    /** Admin: update an existing lesson. */
    fun updateLesson(lessonId: Long, input: LessonInput): Boolean =
        writableDatabase.update(TABLE_LESSONS, lessonValues(input), "$COL_LESSON_ID = ?", arrayOf(lessonId.toString())) > 0

    /** Admin: delete a lesson. Its questions and everyone's progress for it are removed by ON DELETE CASCADE. */
    fun deleteLesson(lessonId: Long): Boolean =
        writableDatabase.delete(TABLE_LESSONS, "$COL_LESSON_ID = ?", arrayOf(lessonId.toString())) > 0

    fun countLessons(): Int = countQuery("SELECT COUNT(*) FROM $TABLE_LESSONS", null)

    private fun Cursor.toLesson(): DisasterCategory {
        val id = getLong(getColumnIndexOrThrow(COL_LESSON_ID))
        val code = getString(getColumnIndexOrThrow(COL_CODE))
        return DisasterCategory(
            id = id,
            code = code,
            name = getString(getColumnIndexOrThrow(COL_TITLE)),
            emoji = getString(getColumnIndexOrThrow(COL_EMOJI)),
            colorRes = LessonStyle.colorFor(code),
            illustrationRes = LessonStyle.illustrationFor(code),
            summary = getString(getColumnIndexOrThrow(COL_SUMMARY)),
            before = splitTips(getString(getColumnIndexOrThrow(COL_BEFORE))),
            during = splitTips(getString(getColumnIndexOrThrow(COL_DURING))),
            after = splitTips(getString(getColumnIndexOrThrow(COL_AFTER))),
            videoSearch = getString(getColumnIndexOrThrow(COL_VIDEO)),
            guideUrl = getString(getColumnIndexOrThrow(COL_GUIDE)),
            badgeTitle = getString(getColumnIndexOrThrow(COL_BADGE)),
            questions = getOfficialQuestions(id)
        )
    }

    // =====================================================================
    // Questions (official lesson exercise + each user's "My Practice")
    // =====================================================================

    private fun questionValues(q: Question) = ContentValues().apply {
        put(COL_LESSON_ID, q.lessonId)
        if (q.ownerId == null) putNull(COL_OWNER_ID) else put(COL_OWNER_ID, q.ownerId)
        put(COL_TEXT, q.text.trim())
        put(COL_OPTION_A, q.options[0].trim())
        put(COL_OPTION_B, q.options[1].trim())
        put(COL_OPTION_C, q.options[2].trim())
        put(COL_OPTION_D, q.options[3].trim())
        put(COL_CORRECT, q.correctIndex)
        put(COL_EXPLANATION, q.explanation.trim())
    }

    /** Official exercise questions of a lesson (written by an admin). */
    fun getOfficialQuestions(lessonId: Long): List<Question> = queryQuestions(
        "SELECT * FROM $TABLE_QUESTIONS WHERE $COL_LESSON_ID = ? AND $COL_OWNER_ID IS NULL ORDER BY $COL_QUESTION_ID",
        arrayOf(lessonId.toString())
    )

    /** One user's own practice questions, newest first, with the lesson each belongs to. */
    fun getPracticeQuestions(userId: Long): List<QuestionRow> {
        val cursor = readableDatabase.rawQuery(
            "SELECT q.*, l.$COL_TITLE, l.$COL_EMOJI, l.$COL_CODE FROM $TABLE_QUESTIONS q " +
                    "JOIN $TABLE_LESSONS l ON l.$COL_LESSON_ID = q.$COL_LESSON_ID " +
                    "WHERE q.$COL_OWNER_ID = ? ORDER BY q.$COL_QUESTION_ID DESC",
            arrayOf(userId.toString())
        )
        val rows = mutableListOf<QuestionRow>()
        while (cursor.moveToNext()) {
            rows.add(
                QuestionRow(
                    question = cursor.toQuestion(),
                    lessonTitle = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
                    lessonEmoji = cursor.getString(cursor.getColumnIndexOrThrow(COL_EMOJI)),
                    lessonCode = cursor.getString(cursor.getColumnIndexOrThrow(COL_CODE))
                )
            )
        }
        cursor.close()
        return rows
    }

    fun getQuestion(questionId: Long): Question? {
        val list = queryQuestions(
            "SELECT * FROM $TABLE_QUESTIONS WHERE $COL_QUESTION_ID = ?", arrayOf(questionId.toString())
        )
        return list.firstOrNull()
    }

    /** Adds a question. Returns the new question id, or -1 on failure. */
    fun insertQuestion(question: Question): Long {
        val values = questionValues(question).apply { put(COL_CREATED_AT, System.currentTimeMillis()) }
        return writableDatabase.insert(TABLE_QUESTIONS, null, values)
    }

    fun updateQuestion(question: Question): Boolean = writableDatabase.update(
        TABLE_QUESTIONS, questionValues(question), "$COL_QUESTION_ID = ?", arrayOf(question.id.toString())
    ) > 0

    fun deleteQuestion(questionId: Long): Boolean =
        writableDatabase.delete(TABLE_QUESTIONS, "$COL_QUESTION_ID = ?", arrayOf(questionId.toString())) > 0

    fun countPracticeQuestions(userId: Long): Int = countQuery(
        "SELECT COUNT(*) FROM $TABLE_QUESTIONS WHERE $COL_OWNER_ID = ?", arrayOf(userId.toString())
    )

    private fun queryQuestions(sql: String, args: Array<String>): List<Question> {
        val cursor = readableDatabase.rawQuery(sql, args)
        val list = mutableListOf<Question>()
        while (cursor.moveToNext()) list.add(cursor.toQuestion())
        cursor.close()
        return list
    }

    private fun Cursor.toQuestion(): Question {
        val ownerIndex = getColumnIndexOrThrow(COL_OWNER_ID)
        return Question(
            text = getString(getColumnIndexOrThrow(COL_TEXT)),
            options = listOf(
                getString(getColumnIndexOrThrow(COL_OPTION_A)),
                getString(getColumnIndexOrThrow(COL_OPTION_B)),
                getString(getColumnIndexOrThrow(COL_OPTION_C)),
                getString(getColumnIndexOrThrow(COL_OPTION_D))
            ),
            correctIndex = getInt(getColumnIndexOrThrow(COL_CORRECT)),
            explanation = getString(getColumnIndexOrThrow(COL_EXPLANATION)),
            id = getLong(getColumnIndexOrThrow(COL_QUESTION_ID)),
            lessonId = getLong(getColumnIndexOrThrow(COL_LESSON_ID)),
            ownerId = if (isNull(ownerIndex)) null else getLong(ownerIndex)
        )
    }

    // =====================================================================
    // Progress (exercise scores and lessons learned, per user)
    // =====================================================================

    /** Progress of one user: lesson id -> (best score, lesson learned). */
    fun getProgress(userId: Long): Map<Long, LessonProgress> {
        val cursor = readableDatabase.query(
            TABLE_PROGRESS, arrayOf(COL_LESSON_ID, COL_BEST_SCORE, COL_LESSON_DONE),
            "$COL_USER_ID = ?", arrayOf(userId.toString()), null, null, null
        )
        val map = mutableMapOf<Long, LessonProgress>()
        while (cursor.moveToNext()) {
            map[cursor.getLong(0)] = LessonProgress(cursor.getInt(1), cursor.getInt(2) == 1)
        }
        cursor.close()
        return map
    }

    /** Saves an exercise score and keeps only the best one. Returns true if it is a new best. */
    fun saveScore(userId: Long, lessonId: Long, percent: Int): Boolean {
        val current = getProgress(userId)[lessonId]
        if (current != null && percent <= current.bestScore) return false
        upsertProgress(userId, lessonId, ContentValues().apply { put(COL_BEST_SCORE, percent) })
        return true
    }

    fun setLessonDone(userId: Long, lessonId: Long) {
        upsertProgress(userId, lessonId, ContentValues().apply { put(COL_LESSON_DONE, 1) })
    }

    /** Updates the user's row for a lesson, or inserts it the first time. */
    private fun upsertProgress(userId: Long, lessonId: Long, changes: ContentValues) {
        val db = writableDatabase
        changes.put(COL_UPDATED_AT, System.currentTimeMillis())
        val where = "$COL_USER_ID = ? AND $COL_LESSON_ID = ?"
        val args = arrayOf(userId.toString(), lessonId.toString())
        if (db.update(TABLE_PROGRESS, changes, where, args) == 0) {
            changes.put(COL_USER_ID, userId)
            changes.put(COL_LESSON_ID, lessonId)
            db.insert(TABLE_PROGRESS, null, changes)
        }
    }

    /** Clears one user's scores, lessons learned and packed items (the account is kept). */
    fun resetProgress(userId: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_PROGRESS, "$COL_USER_ID = ?", arrayOf(userId.toString()))
            db.delete(TABLE_USER_KIT, "$COL_USER_ID = ?", arrayOf(userId.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    // =====================================================================
    // Go-Bag checklist
    // =====================================================================

    fun getKitItems(): List<KitItem> {
        val cursor = readableDatabase.query(TABLE_KIT, null, null, null, null, null, COL_SORT_ORDER)
        val items = mutableListOf<KitItem>()
        while (cursor.moveToNext()) {
            items.add(
                KitItem(
                    id = cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_ID)),
                    name = cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_NAME)),
                    note = cursor.getString(cursor.getColumnIndexOrThrow(COL_ITEM_NOTE))
                )
            )
        }
        cursor.close()
        return items
    }

    fun getPackedItemIds(userId: Long): Set<String> {
        val cursor = readableDatabase.query(
            TABLE_USER_KIT, arrayOf(COL_ITEM_ID), "$COL_USER_ID = ?", arrayOf(userId.toString()), null, null, null
        )
        val ids = mutableSetOf<String>()
        while (cursor.moveToNext()) ids.add(cursor.getString(0))
        cursor.close()
        return ids
    }

    fun setItemPacked(userId: Long, itemId: String, packed: Boolean) {
        val db = writableDatabase
        if (packed) {
            db.insertWithOnConflict(TABLE_USER_KIT, null, ContentValues().apply {
                put(COL_USER_ID, userId)
                put(COL_ITEM_ID, itemId)
                put(COL_PACKED_AT, System.currentTimeMillis())
            }, SQLiteDatabase.CONFLICT_IGNORE)
        } else {
            db.delete(TABLE_USER_KIT, "$COL_USER_ID = ? AND $COL_ITEM_ID = ?", arrayOf(userId.toString(), itemId))
        }
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private fun countQuery(sql: String, args: Array<String>?): Int {
        val cursor = readableDatabase.rawQuery(sql, args)
        val count = if (cursor.moveToFirst()) cursor.getInt(0) else 0
        cursor.close()
        return count
    }

    private fun joinTips(tips: List<String>): String =
        tips.map { it.trim() }.filter { it.isNotEmpty() }.joinToString(TIP_SEPARATOR)

    private fun splitTips(value: String): List<String> =
        value.split(TIP_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }

    companion object {
        const val DATABASE_NAME = "SafeReady.db"
        const val DATABASE_VERSION = 1

        // users table
        const val TABLE_USERS = "users"
        const val COL_USER_ID = "user_id"
        const val COL_NAME = "name"
        const val COL_EMAIL = "email"
        const val COL_PASSWORD = "password_hash"
        const val COL_ROLE = "role"
        const val COL_SCHOOL = "school"
        const val COL_CLASS_LEVEL = "class_level"
        const val COL_AVATAR = "avatar"
        const val COL_CREATED_AT = "created_at"

        // lessons table
        const val TABLE_LESSONS = "lessons"
        const val COL_LESSON_ID = "lesson_id"
        const val COL_CODE = "code"
        const val COL_TITLE = "title"
        const val COL_EMOJI = "emoji"
        const val COL_SUMMARY = "summary"
        const val COL_BEFORE = "before_tips"
        const val COL_DURING = "during_tips"
        const val COL_AFTER = "after_tips"
        const val COL_VIDEO = "video_search"
        const val COL_GUIDE = "guide_url"
        const val COL_BADGE = "badge_title"
        const val COL_CREATED_BY = "created_by"
        const val COL_UPDATED_AT = "updated_at"

        // questions table
        const val TABLE_QUESTIONS = "questions"
        const val COL_QUESTION_ID = "question_id"
        const val COL_OWNER_ID = "owner_id"
        const val COL_TEXT = "question_text"
        const val COL_OPTION_A = "option_a"
        const val COL_OPTION_B = "option_b"
        const val COL_OPTION_C = "option_c"
        const val COL_OPTION_D = "option_d"
        const val COL_CORRECT = "correct_option"
        const val COL_EXPLANATION = "explanation"

        // progress table
        const val TABLE_PROGRESS = "progress"
        const val COL_BEST_SCORE = "best_score"
        const val COL_LESSON_DONE = "lesson_done"

        // Go-Bag tables
        const val TABLE_KIT = "kit_items"
        const val COL_ITEM_ID = "item_id"
        const val COL_ITEM_NAME = "item_name"
        const val COL_ITEM_NOTE = "item_note"
        const val COL_SORT_ORDER = "sort_order"
        const val TABLE_USER_KIT = "user_kit_items"
        const val COL_PACKED_AT = "packed_at"

        /** Tips are stored in one TEXT column, one tip per line. */
        private const val TIP_SEPARATOR = "\n"

        // Accounts created on first run so the app can be marked and demonstrated straight away
        const val DEFAULT_ADMIN_EMAIL = "admin@safeready.com"
        const val DEFAULT_ADMIN_PASSWORD = "Admin@123"
        const val DEMO_STUDENT_EMAIL = "student@safeready.com"
        const val DEMO_STUDENT_PASSWORD = "Student@123"

        /** Code a new user must type to sign up as an admin, so not everyone can choose that role. */
        const val ADMIN_SIGNUP_CODE = "SAFEADMIN2026"

        fun normaliseEmail(email: String): String = email.trim().lowercase()

        @Volatile
        private var instance: DatabaseHelper? = null

        /** One shared helper for the whole app, so every screen uses the same database connection. */
        fun getInstance(context: Context): DatabaseHelper =
            instance ?: synchronized(this) {
                instance ?: DatabaseHelper(context).also { instance = it }
            }
    }
}

/** Values the admin types in the lesson form. */
data class LessonInput(
    val title: String,
    val emoji: String,
    val summary: String,
    val before: List<String>,
    val during: List<String>,
    val after: List<String>,
    val videoSearch: String,
    val guideUrl: String,
    val badgeTitle: String
)

/** A user's practice question together with the lesson it belongs to. */
data class QuestionRow(
    val question: Question,
    val lessonTitle: String,
    val lessonEmoji: String,
    val lessonCode: String
)

/** One user's progress in one lesson. */
data class LessonProgress(val bestScore: Int, val lessonDone: Boolean)
