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
import com.swe401.safeready.data.LessonStyle
import com.swe401.safeready.data.LessonSummary

/** Admin list of all lessons with Questions, Edit and Delete buttons. */
class AdminLessonAdapter(
    private val onEdit: (LessonSummary) -> Unit,
    private val onQuestions: (LessonSummary) -> Unit,
    private val onDelete: (LessonSummary) -> Unit
) : RecyclerView.Adapter<AdminLessonAdapter.ViewHolder>() {

    private var lessons: List<LessonSummary> = emptyList()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val emoji: TextView = view.findViewById(R.id.adminLessonEmoji)
        val title: TextView = view.findViewById(R.id.adminLessonTitle)
        val summary: TextView = view.findViewById(R.id.adminLessonSummary)
        val questions: TextView = view.findViewById(R.id.adminLessonQuestions)
        val questionsButton: ImageButton = view.findViewById(R.id.adminLessonQuestionsButton)
        val editButton: ImageButton = view.findViewById(R.id.adminLessonEditButton)
        val deleteButton: ImageButton = view.findViewById(R.id.adminLessonDeleteButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_admin_lesson, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val lesson = lessons[position]
        val context = holder.itemView.context
        val color = ContextCompat.getColor(context, LessonStyle.colorFor(lesson.code))

        holder.emoji.text = lesson.emoji
        holder.emoji.backgroundTintList = ColorStateList.valueOf(color).withAlpha(50)
        holder.title.text = lesson.title
        holder.summary.text = lesson.summary
        holder.questions.text = context.resources.getQuantityString(
            R.plurals.exercise_question_count, lesson.questionCount, lesson.questionCount
        )
        holder.questions.setTextColor(
            ContextCompat.getColor(context, if (lesson.questionCount == 0) R.color.emergency else R.color.primary)
        )

        holder.itemView.setOnClickListener { onEdit(lesson) }
        holder.editButton.setOnClickListener { onEdit(lesson) }
        holder.questionsButton.setOnClickListener { onQuestions(lesson) }
        holder.deleteButton.setOnClickListener { onDelete(lesson) }
        holder.itemView.contentDescription = "${lesson.title}. ${holder.questions.text}"
    }

    override fun getItemCount(): Int = lessons.size

    @SuppressLint("NotifyDataSetChanged")
    fun submit(newLessons: List<LessonSummary>) {
        lessons = newLessons
        notifyDataSetChanged()
    }
}
