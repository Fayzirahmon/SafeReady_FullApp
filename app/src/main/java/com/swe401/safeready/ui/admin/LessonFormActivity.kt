package com.swe401.safeready.ui.admin

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.swe401.safeready.R
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.DisasterCategory
import com.swe401.safeready.data.LessonInput
import com.swe401.safeready.ui.AuthRouter
import com.swe401.safeready.ui.Motion

/** Admin form to add a new lesson or update an existing one (and delete it in update mode). */
class LessonFormActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private var adminId = -1L
    private var existing: DisasterCategory? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val admin = AuthRouter.requireUser(this, adminOnly = true) ?: return
        adminId = admin.id
        setContentView(R.layout.activity_lesson_form)
        databaseHelper = DatabaseHelper.getInstance(this)

        val lessonId = intent.getLongExtra(EXTRA_LESSON_ID, -1)
        if (lessonId != -1L) {
            existing = databaseHelper.getLesson(lessonId)
            if (existing == null) {
                Toast.makeText(this, R.string.lesson_not_found, Toast.LENGTH_SHORT).show()
                finish()
                return
            }
        }

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(if (existing == null) R.string.lesson_add_title else R.string.lesson_edit_title)

        val saveButton = findViewById<MaterialButton>(R.id.saveLessonButton)
        saveButton.setText(if (existing == null) R.string.save_lesson else R.string.update_lesson)
        saveButton.setOnClickListener { save() }
        Motion.springPress(saveButton)

        existing?.let { lesson ->
            fillForm(lesson)
            val questionsButton = findViewById<MaterialButton>(R.id.lessonQuestionsButton)
            questionsButton.visibility = View.VISIBLE
            questionsButton.text = getString(R.string.admin_manage_questions_count, lesson.questions.size)
            questionsButton.setOnClickListener { openQuestions(lesson.id) }

            val deleteButton = findViewById<MaterialButton>(R.id.deleteLessonButton)
            deleteButton.visibility = View.VISIBLE
            deleteButton.setOnClickListener { confirmDelete(lesson) }
        }
        if (existing == null) setText(R.id.lessonEmojiInput, DEFAULT_EMOJI)
    }

    private fun fillForm(lesson: DisasterCategory) {
        setText(R.id.lessonTitleInput, lesson.name)
        setText(R.id.lessonEmojiInput, lesson.emoji)
        setText(R.id.lessonSummaryInput, lesson.summary)
        setText(R.id.lessonBeforeInput, lesson.before.joinToString("\n"))
        setText(R.id.lessonDuringInput, lesson.during.joinToString("\n"))
        setText(R.id.lessonAfterInput, lesson.after.joinToString("\n"))
        setText(R.id.lessonVideoInput, lesson.videoSearch)
        setText(R.id.lessonGuideInput, lesson.guideUrl)
        setText(R.id.lessonBadgeInput, lesson.badgeTitle)
    }

    private fun setText(id: Int, value: String) = findViewById<TextInputEditText>(id).setText(value)

    private fun text(id: Int): String = findViewById<TextInputEditText>(id).text?.toString()?.trim().orEmpty()

    /** One tip per line; empty lines are ignored. */
    private fun tips(id: Int): List<String> = text(id).lines().map { it.trim() }.filter { it.isNotEmpty() }

    private fun setError(layoutId: Int, message: String?): Boolean {
        findViewById<TextInputLayout>(layoutId).error = message
        return message == null
    }

    private fun save() {
        val title = text(R.id.lessonTitleInput)
        val emoji = text(R.id.lessonEmojiInput)
        val summary = text(R.id.lessonSummaryInput)
        val before = tips(R.id.lessonBeforeInput)
        val during = tips(R.id.lessonDuringInput)
        val after = tips(R.id.lessonAfterInput)
        val guideUrl = text(R.id.lessonGuideInput)

        // Validate each field; every check runs so all problems are shown at once
        val titleTaken = databaseHelper.getLessonSummaries()
            .any { it.title.equals(title, ignoreCase = true) && it.id != existing?.id }
        val checks = listOf(
            setError(R.id.lessonTitleLayout, when {
                title.isEmpty() -> getString(R.string.error_lesson_title)
                titleTaken -> getString(R.string.error_lesson_title_taken)
                else -> null
            }),
            setError(R.id.lessonEmojiLayout, if (emoji.isEmpty()) getString(R.string.error_lesson_emoji) else null),
            setError(R.id.lessonSummaryLayout, if (summary.length < 20) getString(R.string.error_lesson_summary) else null),
            setError(R.id.lessonBeforeLayout, if (before.isEmpty()) getString(R.string.error_tips) else null),
            setError(R.id.lessonDuringLayout, if (during.isEmpty()) getString(R.string.error_tips) else null),
            setError(R.id.lessonAfterLayout, if (after.isEmpty()) getString(R.string.error_tips) else null),
            setError(R.id.lessonGuideLayout,
                if (guideUrl.isNotEmpty() && (!guideUrl.startsWith("http") || !Patterns.WEB_URL.matcher(guideUrl).matches()))
                    getString(R.string.error_url) else null)
        )
        if (checks.any { !it }) {
            Motion.hapticReject(findViewById(R.id.saveLessonButton))
            return
        }

        val input = LessonInput(
            title = title,
            emoji = emoji,
            summary = summary,
            before = before,
            during = during,
            after = after,
            videoSearch = text(R.id.lessonVideoInput),
            guideUrl = guideUrl,
            badgeTitle = text(R.id.lessonBadgeInput).ifEmpty { "$title Ready" }
        )

        val lesson = existing
        if (lesson == null) {
            // Add service
            val newId = databaseHelper.insertLesson(input, adminId)
            if (newId == -1L) {
                Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show()
                return
            }
            Toast.makeText(this, R.string.lesson_added, Toast.LENGTH_LONG).show()
            // A new lesson has no exercise yet, so go straight to its question list
            openQuestions(newId)
            finish()
        } else {
            // Update service
            if (databaseHelper.updateLesson(lesson.id, input)) {
                Toast.makeText(this, R.string.lesson_updated, Toast.LENGTH_SHORT).show()
                finish()
            } else {
                Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openQuestions(lessonId: Long) {
        startActivity(
            Intent(this, AdminQuestionsActivity::class.java)
                .putExtra(AdminQuestionsActivity.EXTRA_LESSON_ID, lessonId)
        )
    }

    /** Delete service, with a confirmation dialog first. */
    private fun confirmDelete(lesson: DisasterCategory) {
        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.admin_delete_lesson_title, lesson.name))
            .setMessage(getString(R.string.admin_delete_lesson_message, lesson.questions.size))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                if (databaseHelper.deleteLesson(lesson.id)) {
                    Toast.makeText(this, getString(R.string.admin_lesson_deleted, lesson.name), Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    companion object {
        const val EXTRA_LESSON_ID = "extra_lesson_id"
        private const val DEFAULT_EMOJI = "📘"
    }
}
