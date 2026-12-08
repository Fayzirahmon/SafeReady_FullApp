package com.swe401.safeready.ui.admin

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.swe401.safeready.R
import com.swe401.safeready.adapters.QuestionAdapter
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.QuestionRow
import com.swe401.safeready.ui.AuthRouter
import com.swe401.safeready.ui.Motion
import com.swe401.safeready.ui.QuestionFormActivity

/** Admin: the official exercise questions of one lesson, with Add, Update and Delete. */
class AdminQuestionsActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var adapter: QuestionAdapter
    private var lessonId = -1L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (AuthRouter.requireUser(this, adminOnly = true) == null) return
        setContentView(R.layout.activity_admin_questions)
        databaseHelper = DatabaseHelper.getInstance(this)
        lessonId = intent.getLongExtra(EXTRA_LESSON_ID, -1)

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        adapter = QuestionAdapter(
            onEdit = { row -> openForm(row.question.id) },
            onDelete = { row -> confirmDelete(row) }
        )
        val list = findViewById<RecyclerView>(R.id.adminQuestionList)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = adapter

        val addButton = findViewById<ExtendedFloatingActionButton>(R.id.addQuestionButton)
        addButton.setOnClickListener { openForm(null) }
        Motion.springPress(addButton)
    }

    override fun onResume() {
        super.onResume()
        if (!::adapter.isInitialized) return
        loadQuestions()
    }

    private fun loadQuestions() {
        val lesson = databaseHelper.getLesson(lessonId)
        if (lesson == null) {
            finish() // the lesson was deleted
            return
        }
        supportActionBar?.title = getString(R.string.admin_questions_title, lesson.name)
        findViewById<TextView>(R.id.adminQuestionsIntro).text =
            resources.getQuantityString(R.plurals.admin_questions_intro, lesson.questions.size, lesson.questions.size)

        val rows = lesson.questions.map { QuestionRow(it, lesson.name, lesson.emoji, lesson.code) }
        adapter.submit(rows)
        findViewById<View>(R.id.adminQuestionEmpty).visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
    }

    /** Add (questionId = null) or update an official question of this lesson. */
    private fun openForm(questionId: Long?) {
        val intent = Intent(this, QuestionFormActivity::class.java)
            .putExtra(QuestionFormActivity.EXTRA_OFFICIAL, true)
            .putExtra(QuestionFormActivity.EXTRA_LESSON_ID, lessonId)
        if (questionId != null) intent.putExtra(QuestionFormActivity.EXTRA_QUESTION_ID, questionId)
        startActivity(intent)
    }

    private fun confirmDelete(row: QuestionRow) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.delete_question_title)
            .setMessage(getString(R.string.delete_question_message, row.question.text))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                if (databaseHelper.deleteQuestion(row.question.id)) {
                    Toast.makeText(this, R.string.question_deleted, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show()
                }
                loadQuestions()
            }
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    companion object {
        const val EXTRA_LESSON_ID = "extra_lesson_id"
    }
}
