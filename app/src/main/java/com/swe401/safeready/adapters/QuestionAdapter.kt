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
import com.swe401.safeready.data.QuestionRow

/**
 * List of questions with Edit and Delete buttons.
 * Used by the user's My Practice page and by the admin's lesson question list.
 */
class QuestionAdapter(
    private val onEdit: (QuestionRow) -> Unit,
    private val onDelete: (QuestionRow) -> Unit
) : RecyclerView.Adapter<QuestionAdapter.ViewHolder>() {

    private var rows: List<QuestionRow> = emptyList()

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val emoji: TextView = view.findViewById(R.id.questionEmoji)
        val lesson: TextView = view.findViewById(R.id.questionLesson)
        val text: TextView = view.findViewById(R.id.questionTextView)
        val answer: TextView = view.findViewById(R.id.questionAnswer)
        val edit: ImageButton = view.findViewById(R.id.questionEditButton)
        val delete: ImageButton = view.findViewById(R.id.questionDeleteButton)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_question, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val row = rows[position]
        val question = row.question
        val color = ContextCompat.getColor(holder.itemView.context, LessonStyle.colorFor(row.lessonCode))

        holder.emoji.text = row.lessonEmoji
        holder.emoji.backgroundTintList = ColorStateList.valueOf(color).withAlpha(50)
        holder.lesson.text = row.lessonTitle
        holder.text.text = "${position + 1}. ${question.text}"
        val letter = 'A' + question.correctIndex
        holder.answer.text = "✓ $letter. ${question.options[question.correctIndex]}"

        holder.itemView.setOnClickListener { onEdit(row) }
        holder.edit.setOnClickListener { onEdit(row) }
        holder.delete.setOnClickListener { onDelete(row) }
        holder.itemView.contentDescription = "${row.lessonTitle}. ${question.text}"
    }

    override fun getItemCount(): Int = rows.size

    @SuppressLint("NotifyDataSetChanged")
    fun submit(newRows: List<QuestionRow>) {
        rows = newRows
        notifyDataSetChanged()
    }
}
