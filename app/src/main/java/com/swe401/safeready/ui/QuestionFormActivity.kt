package com.swe401.safeready.ui

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.swe401.safeready.R
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.LessonSummary
import com.swe401.safeready.data.Question
import com.swe401.safeready.data.User

/**
 * Form to add or update one multiple choice question.
 *  - User (My Practice): the question belongs to the user (owner_id = user id).
 *  - Admin (lesson exercise): EXTRA_OFFICIAL = true, the question is an official lesson question (owner_id = NULL).
 * In update mode the question can also be deleted.
 */
class QuestionFormActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var user: User
    private lateinit var lessons: List<LessonSummary>
    private lateinit var lessonSpinner: Spinner
    private lateinit var correctGroup: RadioGroup
    private var official = false
    private var existing: Question? = null

    private val optionLayoutIds = listOf(R.id.optionALayout, R.id.optionBLayout, R.id.optionCLayout, R.id.optionDLayout)
    private val optionInputIds = listOf(R.id.optionAInput, R.id.optionBInput, R.id.optionCInput, R.id.optionDInput)
    private val correctIds = listOf(R.id.correctA, R.id.correctB, R.id.correctC, R.id.correctD)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        official = intent.getBooleanExtra(EXTRA_OFFICIAL, false)
        // Official questions are for admins only; practice questions are for students and parents
        user = AuthRouter.requireUser(this, adminOnly = official) ?: return
        setContentView(R.layout.activity_question_form)
        databaseHelper = DatabaseHelper.getInstance(this)

        // Update mode: load the question and make sure this user is allowed to change it
        val questionId = intent.getLongExtra(EXTRA_QUESTION_ID, -1)
        if (questionId != -1L) {
            val question = databaseHelper.getQuestion(questionId)
            val allowed = question != null &&
                    (if (official) question.ownerId == null else question.ownerId == user.id)
            if (!allowed) {
                Toast.makeText(this, R.string.question_not_found, Toast.LENGTH_SHORT).show()
                finish()
                return
            }
            existing = question
        }

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(if (existing == null) R.string.question_add_title else R.string.question_edit_title)
        findViewById<TextView>(R.id.formIntro).setText(
            if (official) R.string.question_intro_official else R.string.question_intro_practice
        )

        // Lesson dropdown filled from the lessons table
        lessons = databaseHelper.getLessonSummaries()
        lessonSpinner = findViewById(R.id.lessonSpinner)
        lessonSpinner.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item, lessons.map { "${it.emoji}  ${it.title}" }
        )
        val presetLesson = existing?.lessonId ?: intent.getLongExtra(EXTRA_LESSON_ID, -1)
        lessonSpinner.setSelection(lessons.indexOfFirst { it.id == presetLesson }.coerceAtLeast(0))
        // An official question always stays in the lesson the admin opened
        lessonSpinner.isEnabled = !official

        correctGroup = findViewById(R.id.correctGroup)
        correctGroup.setOnCheckedChangeListener { _, _ -> findViewById<View>(R.id.correctError).visibility = View.GONE }

        existing?.let { fillForm(it) }

        val saveButton = findViewById<MaterialButton>(R.id.saveQuestionButton)
        saveButton.setText(if (existing == null) R.string.save_question else R.string.update_question)
        saveButton.setOnClickListener { save() }
        Motion.springPress(saveButton)

        val deleteButton = findViewById<MaterialButton>(R.id.deleteQuestionButton)
        if (existing != null) {
            deleteButton.visibility = View.VISIBLE
            deleteButton.setOnClickListener { confirmDelete() }
        }
    }

    private fun fillForm(question: Question) {
        findViewById<TextInputEditText>(R.id.questionInput).setText(question.text)
        optionInputIds.forEachIndexed { i, id -> findViewById<TextInputEditText>(id).setText(question.options[i]) }
        correctGroup.check(correctIds[question.correctIndex])
        findViewById<TextInputEditText>(R.id.explanationInput).setText(question.explanation)
    }

    private fun text(id: Int): String = findViewById<TextInputEditText>(id).text?.toString()?.trim().orEmpty()

    private fun save() {
        if (lessons.isEmpty()) {
            Toast.makeText(this, R.string.error_no_lessons, Toast.LENGTH_SHORT).show()
            return
        }
        val questionText = text(R.id.questionInput)
        val options = optionInputIds.map { text(it) }
        val correctIndex = correctIds.indexOf(correctGroup.checkedRadioButtonId)

        // Validation with the message shown under each field
        val questionLayout = findViewById<TextInputLayout>(R.id.questionLayout)
        questionLayout.error = when {
            questionText.isEmpty() -> getString(R.string.error_question_empty)
            questionText.length < 10 -> getString(R.string.error_question_short)
            else -> null
        }
        var optionsOk = true
        optionLayoutIds.forEachIndexed { i, layoutId ->
            val layout = findViewById<TextInputLayout>(layoutId)
            val value = options[i]
            layout.error = when {
                value.isEmpty() -> getString(R.string.error_option_empty)
                options.take(i).any { it.equals(value, ignoreCase = true) } -> getString(R.string.error_option_duplicate)
                else -> null
            }
            if (layout.error != null) optionsOk = false
        }
        val correctError = findViewById<View>(R.id.correctError)
        correctError.visibility = if (correctIndex < 0) View.VISIBLE else View.GONE

        if (questionLayout.error != null || !optionsOk || correctIndex < 0) {
            Motion.hapticReject(correctGroup)
            return
        }

        val explanation = text(R.id.explanationInput).ifEmpty {
            "The correct answer is ${'A' + correctIndex}. ${options[correctIndex]}."
        }
        val question = Question(
            text = questionText,
            options = options,
            correctIndex = correctIndex,
            explanation = explanation,
            id = existing?.id ?: 0,
            lessonId = lessons[lessonSpinner.selectedItemPosition].id,
            ownerId = if (official) null else user.id
        )

        val ok = if (existing == null) {
            databaseHelper.insertQuestion(question) != -1L   // Add service
        } else {
            databaseHelper.updateQuestion(question)          // Update service
        }
        if (!ok) {
            Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show()
            return
        }
        Toast.makeText(
            this, if (existing == null) R.string.question_added else R.string.question_updated, Toast.LENGTH_SHORT
        ).show()
        finish()
    }

    /** Delete service, with a confirmation dialog first. */
    private fun confirmDelete() {
        val question = existing ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_question_title)
            .setMessage(getString(R.string.delete_question_message, question.text))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                if (databaseHelper.deleteQuestion(question.id)) {
                    Toast.makeText(this, R.string.question_deleted, Toast.LENGTH_SHORT).show()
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
        const val EXTRA_QUESTION_ID = "extra_question_id"
        const val EXTRA_LESSON_ID = "extra_lesson_id"
        const val EXTRA_OFFICIAL = "extra_official"
    }
}
