package com.swe401.safeready.ui.fragments

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.swe401.safeready.R
import com.swe401.safeready.adapters.CategoryAdapter
import com.swe401.safeready.data.ProgressStore
import com.swe401.safeready.ui.LessonActivity

/** List of available lessons, read from the lessons table and shown in a RecyclerView. */
class CategoriesFragment : Fragment(R.layout.fragment_categories) {

    private lateinit var adapter: CategoryAdapter
    private lateinit var list: RecyclerView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val store = ProgressStore(requireContext())
        adapter = CategoryAdapter(store.lessons, store) { category ->
            // Explicit intent carrying the chosen lesson id
            val intent = Intent(requireContext(), LessonActivity::class.java)
                .putExtra(LessonActivity.EXTRA_CATEGORY_ID, category.id)
            startActivity(intent)
        }
        list = view.findViewById(R.id.categoryList)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        // Reload from the database each time, so lessons added by an admin and new scores appear
        val store = ProgressStore(requireContext())
        adapter.update(store.lessons, store)
        view?.findViewById<TextView>(R.id.categoryCount)?.text =
            resources.getQuantityString(R.plurals.lesson_count, store.lessons.size, store.lessons.size)
    }
}
