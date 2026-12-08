package com.swe401.safeready.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.swe401.safeready.R
import com.swe401.safeready.adapters.QuestionAdapter
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.QuestionRow
import com.swe401.safeready.data.Session
import com.swe401.safeready.ui.Motion
import com.swe401.safeready.ui.QuestionFormActivity
import com.swe401.safeready.ui.QuizActivity

/**
 * My Practice (user page): the user's own practice questions.
 * List (RecyclerView) + Add (button) + Update (tap a question) + Delete (bin icon, with confirmation).
 */
class PracticeFragment : Fragment(R.layout.fragment_practice) {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var adapter: QuestionAdapter
    private var userId = Session.NO_USER

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        databaseHelper = DatabaseHelper.getInstance(requireContext())
        userId = Session(requireContext()).userId

        adapter = QuestionAdapter(
            onEdit = { row -> openForm(row.question.id) },
            onDelete = { row -> confirmDelete(row) }
        )
        val list = view.findViewById<RecyclerView>(R.id.practiceList)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter

        val addButton = view.findViewById<ExtendedFloatingActionButton>(R.id.practiceAddButton)
        addButton.setOnClickListener { openForm(null) }
        Motion.springPress(addButton)

        // Shrink the button to an icon while scrolling down, show the label again when scrolling up
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0) addButton.shrink() else if (dy < 0) addButton.extend()
            }
        })

        view.findViewById<MaterialButton>(R.id.practiceStartButton).setOnClickListener {
            // Explicit intent: run the user's own questions as a quiz
            startActivity(
                Intent(requireContext(), QuizActivity::class.java)
                    .putExtra(QuizActivity.EXTRA_PRACTICE, true)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        loadQuestions() // refresh after adding or editing a question
    }

    /** List service: read this user's questions from the database. */
    private fun loadQuestions() {
        val view = view ?: return
        val rows = databaseHelper.getPracticeQuestions(userId)
        adapter.submit(rows)

        view.findViewById<TextView>(R.id.practiceCount).text =
            resources.getQuantityString(R.plurals.practice_count, rows.size, rows.size)
        view.findViewById<View>(R.id.practiceEmpty).visibility = if (rows.isEmpty()) View.VISIBLE else View.GONE
        view.findViewById<MaterialButton>(R.id.practiceStartButton).isEnabled = rows.isNotEmpty()
    }

    /** Add (questionId = null) or update (questionId set) through the question form. */
    private fun openForm(questionId: Long?) {
        val intent = Intent(requireContext(), QuestionFormActivity::class.java)
        if (questionId != null) intent.putExtra(QuestionFormActivity.EXTRA_QUESTION_ID, questionId)
        startActivity(intent)
    }

    /** Delete service, with a confirmation dialog first. */
    private fun confirmDelete(row: QuestionRow) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_question_title)
            .setMessage(getString(R.string.delete_question_message, row.question.text))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                if (databaseHelper.deleteQuestion(row.question.id)) {
                    Toast.makeText(requireContext(), R.string.question_deleted, Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(requireContext(), R.string.save_failed, Toast.LENGTH_SHORT).show()
                }
                loadQuestions()
            }
            .show()
    }
}
