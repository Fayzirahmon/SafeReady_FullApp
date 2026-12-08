package com.swe401.safeready.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.swe401.safeready.R
import com.swe401.safeready.adapters.CategoryAdapter
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.ProgressStore
import kotlin.math.roundToInt

/** Shows the exercise score, stars and any newly unlocked badges. */
class ResultActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_result)

        if (AuthRouter.requireUser(this, adminOnly = false) == null) return

        val practiceMode = intent.getBooleanExtra(EXTRA_PRACTICE, false)
        val category = if (practiceMode) null
        else DatabaseHelper.getInstance(this).getLesson(intent.getLongExtra(EXTRA_CATEGORY_ID, -1))
        if (!practiceMode && category == null) {
            finish()
            return
        }
        val correct = intent.getIntExtra(EXTRA_CORRECT, 0)
        val total = intent.getIntExtra(EXTRA_TOTAL, 1).coerceAtLeast(1)
        val percent = (correct * 100f / total).roundToInt()

        val store = ProgressStore(this)
        // Lesson exercise: save the score once (not again after a screen rotation) and find new badges.
        // My Practice scores are not saved, because users write those questions themselves.
        val newBadges = if (category != null && savedInstanceState == null) {
            val before = store.unlockedBadgeIds()
            store.saveScore(category.id, percent)
            store.badges().filter { it.unlocked && it.id !in before }
        } else {
            emptyList()
        }

        val topic = category?.name?.lowercase() ?: "disaster"
        val (emoji, title, message) = when {
            percent >= 80 -> Triple("🎉", "Excellent!", "You really know how to stay safe during a $topic.")
            percent >= 60 -> Triple("👍", "Good job!", "You are well prepared. Review the tips you missed to become an expert.")
            percent >= 40 -> Triple("💪", "Keep going!", "Read the lesson again and retry to improve your score.")
            else -> Triple("📖", "Let's review", "Go back to the lesson, then try the exercise again.")
        }

        findViewById<TextView>(R.id.resultEmoji).text = emoji
        findViewById<TextView>(R.id.resultTitle).text = title
        findViewById<TextView>(R.id.resultCategory).text = if (category != null) {
            "${category.emoji} ${category.name} exercise · $correct of $total correct"
        } else {
            getString(R.string.practice_result_line, correct, total)
        }
        Motion.countUp(findViewById(R.id.resultScore), percent, suffix = "%")
        findViewById<TextView>(R.id.resultStars).text = CategoryAdapter.starsFor(percent)
        findViewById<TextView>(R.id.resultMessage).text = if (category != null) {
            message + "\nBest score: ${store.bestScore(category.id)}% · Preparedness score: ${store.preparednessScore()}/100"
        } else {
            getString(R.string.practice_result_message)
        }

        val ring = findViewById<CircularProgressIndicator>(R.id.resultRing)
        ring.setIndicatorColor(ContextCompat.getColor(this, category?.colorRes ?: R.color.primary))
        ring.setProgressCompat(percent, true)

        // Celebrate: emoji springs in, stars pop after the score has counted up
        Motion.popIn(findViewById(R.id.resultEmoji), 100)
        Motion.popIn(findViewById(R.id.resultStars), 900)
        Motion.staggerIn(listOf(findViewById(R.id.retryButton), findViewById(R.id.shareButton), findViewById(R.id.homeButton)), 400)
        listOf(R.id.retryButton, R.id.shareButton, R.id.homeButton).forEach { Motion.springPress(findViewById(it)) }
        if (percent >= 80 && savedInstanceState == null) Motion.hapticConfirm(findViewById(R.id.resultEmoji))

        if (newBadges.isNotEmpty()) {
            findViewById<View>(R.id.newBadgeCard).visibility = View.VISIBLE
            Motion.popIn(findViewById(R.id.newBadgeCard), 1100)
            findViewById<TextView>(R.id.newBadgeText).text =
                newBadges.joinToString("\n") { "${it.emoji}  ${it.title}" }
        }

        findViewById<MaterialButton>(R.id.retryButton).setOnClickListener {
            startActivity(
                Intent(this, QuizActivity::class.java)
                    .putExtra(QuizActivity.EXTRA_CATEGORY_ID, category?.id ?: -1L)
                    .putExtra(QuizActivity.EXTRA_PRACTICE, practiceMode)
            )
            finish()
        }
        findViewById<MaterialButton>(R.id.shareButton).setOnClickListener {
            val exercise = category?.name ?: "My Practice"
            ImplicitIntents.shareText(
                this,
                "I scored $percent% in the $exercise safety exercise on SafeReady! " +
                        "${CategoryAdapter.starsFor(percent)} Do you know what to do in a $topic?"
            )
        }
        findViewById<MaterialButton>(R.id.homeButton).setOnClickListener {
            // Return to the existing main screen instead of stacking a new one
            val intent = Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_OPEN_HOME, true)
            startActivity(intent)
            finish()
        }
    }

    companion object {
        const val EXTRA_CATEGORY_ID = "extra_category_id"
        const val EXTRA_CORRECT = "extra_correct"
        const val EXTRA_TOTAL = "extra_total"
        const val EXTRA_PRACTICE = "extra_practice"
    }
}
