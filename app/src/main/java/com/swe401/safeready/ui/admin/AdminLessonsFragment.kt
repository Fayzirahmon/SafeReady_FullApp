package com.swe401.safeready.ui.admin

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.swe401.safeready.R
import com.swe401.safeready.adapters.AdminLessonAdapter
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.LessonSummary
import com.swe401.safeready.ui.Motion

/** Admin: list of all lessons, with Add, Update (lesson and its questions) and Delete. */
class AdminLessonsFragment : Fragment(R.layout.fragment_admin_lessons) {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var adapter: AdminLessonAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        databaseHelper = DatabaseHelper.getInstance(requireContext())

        adapter = AdminLessonAdapter(
            onEdit = { lesson -> openLessonForm(lesson.id) },
            onQuestions = { lesson -> openQuestions(lesson.id) },
            onDelete = { lesson -> confirmDelete(lesson) }
        )
        val list = view.findViewById<RecyclerView>(R.id.adminLessonList)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter

        val addButton = view.findViewById<ExtendedFloatingActionButton>(R.id.addLessonButton)
        addButton.setOnClickListener { openLessonForm(null) }
        Motion.springPress(addButton)
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0) addButton.shrink() else if (dy < 0) addButton.extend()
            }
        })
    }

    override fun onResume() {
        super.onResume()
        loadLessons()
    }

    /** List service: all lessons with their number of exercise questions. */
    private fun loadLessons() {
        val view = view ?: return
        val lessons = databaseHelper.getLessonSummaries()
        adapter.submit(lessons)
        view.findViewById<View>(R.id.adminLessonEmpty).visibility = if (lessons.isEmpty()) View.VISIBLE else View.GONE
        (activity as? AdminActivity)?.refreshStats()
    }

    /** Add (lessonId = null) or update (lessonId set) through the lesson form. */
    private fun openLessonForm(lessonId: Long?) {
        val intent = Intent(requireContext(), LessonFormActivity::class.java)
        if (lessonId != null) intent.putExtra(LessonFormActivity.EXTRA_LESSON_ID, lessonId)
        startActivity(intent)
    }

    private fun openQuestions(lessonId: Long) {
        startActivity(
            Intent(requireContext(), AdminQuestionsActivity::class.java)
                .putExtra(AdminQuestionsActivity.EXTRA_LESSON_ID, lessonId)
        )
    }

    /** Delete service, with a confirmation dialog that explains what else is removed. */
    private fun confirmDelete(lesson: LessonSummary) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.admin_delete_lesson_title, lesson.title))
            .setMessage(getString(R.string.admin_delete_lesson_message, lesson.questionCount))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.action_delete) { _, _ ->
                if (databaseHelper.deleteLesson(lesson.id)) {
                    Toast.makeText(requireContext(), getString(R.string.admin_lesson_deleted, lesson.title), Toast.LENGTH_SHORT).show()
                    loadLessons()
                } else {
                    Toast.makeText(requireContext(), R.string.save_failed, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }
}
