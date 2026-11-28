package com.mcorp.biobac.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.mcorp.biobac.R
import com.mcorp.biobac.data.Content
import com.mcorp.biobac.data.Page
import com.mcorp.biobac.data.Prefs
import com.mcorp.biobac.data.Question
import com.mcorp.biobac.data.Quiz
import com.mcorp.biobac.data.Section
import com.mcorp.biobac.databinding.ActivityListBinding
import java.text.DecimalFormat
import com.google.android.material.R as M

/** QCM interactif : l'élève coche, valide, puis voit sa note et la correction. */
class QuizActivity : BaseActivity() {
    private lateinit var binding: ActivityListBinding
    private lateinit var id: String
    private var questions: List<Question> = emptyList()
    private var selected: List<BooleanArray> = emptyList()
    private var validated = false
    private var newBest = false
    private val adapter = QuizAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets(binding.root, binding.appBar, binding.bottomBar)

        id = intent.getStringExtra(EXTRA_ID).orEmpty()
        val page: Page? = Content.page(id)
        if (page == null || page.questions.isEmpty()) {
            setupToolbar(binding.toolbar, getString(R.string.section_qcm))
            binding.empty.setText(R.string.page_missing)
            binding.empty.show(true)
            return
        }
        questions = page.questions
        selected = questions.map { BooleanArray(it.options.size) }
        savedInstanceState?.let { state ->
            state.getBooleanArray(STATE_SELECTED)?.let { flat ->
                var offset = 0
                for (answers in selected) {
                    for (i in answers.indices) answers[i] = flat.getOrElse(offset + i) { false }
                    offset += answers.size
                }
            }
            validated = state.getBoolean(STATE_VALIDATED)
        }
        Prefs.lastPage = id
        setupToolbar(binding.toolbar, page.entry.displayTitle, getString(Section.QCM.title))

        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter
        binding.list.limitContentWidth()
        binding.list.itemAnimator = null

        binding.actions.show(true)
        binding.bottomText.show(true)
        binding.primaryButton.show(true)
        // Le bouton garde sa largeur naturelle ; le texte d'état prend la place restante.
        binding.primaryButton.layoutParams = LinearLayout.LayoutParams(-2, -2)
        binding.primaryButton.maxLines = 1
        binding.primaryButton.setOnClickListener { if (validated) restart() else confirmValidate() }
        refreshBottomBar()
    }

    private fun answeredCount() = selected.count { answers -> answers.any { it } }

    private fun refreshBottomBar() {
        if (validated) {
            val score = Quiz.score(questions, selected)
            binding.bottomText.text = getString(R.string.quiz_score, score, questions.size)
            binding.primaryButton.setText(R.string.quiz_retry)
            binding.primaryButton.setIconResource(R.drawable.ic_refresh)
        } else {
            binding.bottomText.text = getString(R.string.quiz_answered, answeredCount(), questions.size)
            binding.primaryButton.setText(R.string.quiz_validate)
            binding.primaryButton.icon = null
        }
    }

    private fun confirmValidate() {
        val missing = questions.size - answeredCount()
        if (missing == 0) {
            validate()
            return
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.quiz_confirm_title)
            .setMessage(getString(R.string.quiz_confirm_text, missing))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.ok) { _, _ -> validate() }
            .show()
    }

    private fun validate() {
        validated = true
        val score = Quiz.score(questions, selected)
        newBest = Prefs.saveScore(id, score) && score > 0
        Prefs.setDone(id, true)
        adapter.notifyDataSetChanged()
        binding.list.scrollToPosition(0)
        refreshBottomBar()
    }

    private fun restart() {
        validated = false
        newBest = false
        selected.forEach { it.fill(false) }
        adapter.notifyDataSetChanged()
        binding.list.scrollToPosition(0)
        refreshBottomBar()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBooleanArray(STATE_SELECTED, selected.flatMap { it.asIterable() }.toBooleanArray())
        outState.putBoolean(STATE_VALIDATED, validated)
    }

    private inner class QuizAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = questions.size + 1
        override fun getItemViewType(position: Int) = if (position == 0) 0 else 1

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val context = parent.context
            val box = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = RecyclerView.LayoutParams(-1, -2).apply {
                    setMargins(context.dp(16), context.dp(6), context.dp(16), context.dp(6))
                }
                setPadding(context.dp(16), context.dp(14), context.dp(16), context.dp(12))
            }
            return object : RecyclerView.ViewHolder(box) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val box = holder.itemView as LinearLayout
            box.removeAllViews()
            if (position == 0) bindHeader(box) else bindQuestion(box, position - 1)
        }

        private fun label(box: LinearLayout, text: CharSequence, style: Int, color: Int, sizeSp: Float? = null): TextView =
            TextView(box.context).apply {
                this.text = text
                setTextAppearance(style)
                setTextColor(color)
                if (sizeSp != null) setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp * Prefs.textScale)
                box.addView(this, LinearLayout.LayoutParams(-1, -2))
            }

        private fun bindHeader(box: LinearLayout) {
            val context = box.context
            if (!validated) {
                box.background = BlockAdapter.rounded(context, context.themeColor(M.attr.colorSecondaryContainer), 16)
                val color = context.themeColor(M.attr.colorOnSecondaryContainer)
                label(box, getString(R.string.quiz_intro), M.style.TextAppearance_Material3_BodyLarge, color)
                val best = Prefs.bestScore(id)
                if (best >= 0) {
                    label(box, getString(R.string.item_score, best, questions.size), M.style.TextAppearance_Material3_LabelLarge, color)
                        .setPadding(0, context.dp(6), 0, 0)
                }
                return
            }
            val score = Quiz.score(questions, selected)
            val ratio = score.toFloat() / questions.size
            box.background = BlockAdapter.rounded(context, context.themeColor(M.attr.colorPrimaryContainer), 20)
            val color = context.themeColor(M.attr.colorOnPrimaryContainer)
            label(box, getString(R.string.quiz_score, score, questions.size), M.style.TextAppearance_Material3_DisplaySmall, color)
                .gravity = Gravity.CENTER
            val note = DecimalFormat("0.#").format(Quiz.noteOn20(score, questions.size))
            label(box, getString(R.string.quiz_score_note, note), M.style.TextAppearance_Material3_TitleMedium, color)
                .gravity = Gravity.CENTER
            val message = when {
                ratio >= 0.85f -> R.string.quiz_result_great
                ratio >= 0.6f -> R.string.quiz_result_good
                ratio >= 0.4f -> R.string.quiz_result_fair
                else -> R.string.quiz_result_low
            }
            label(box, getString(message), M.style.TextAppearance_Material3_BodyLarge, color).apply {
                gravity = Gravity.CENTER
                setPadding(0, context.dp(8), 0, 0)
            }
            if (newBest) {
                label(box, getString(R.string.quiz_new_best), M.style.TextAppearance_Material3_LabelLarge, color).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, context.dp(4), 0, 0)
                }
            }
        }

        private fun bindQuestion(box: LinearLayout, index: Int) {
            val context = box.context
            val question = questions[index]
            val answers = selected[index]
            box.background = BlockAdapter.rounded(context, context.themeColor(M.attr.colorSurfaceContainerLow), 16)
            val okColor = ContextCompat.getColor(context, R.color.quiz_ok_fg)
            val koColor = ContextCompat.getColor(context, R.color.quiz_ko_fg)

            val number = getString(R.string.quiz_question_number, index + 1)
            if (validated) {
                val correct = Quiz.isCorrect(question, answers)
                val verdict = getString(if (correct) R.string.quiz_correct else R.string.quiz_wrong)
                label(box, "$number · $verdict", M.style.TextAppearance_Material3_LabelLarge, if (correct) okColor else koColor)
            } else {
                label(box, number, M.style.TextAppearance_Material3_LabelLarge, context.themeColor(androidx.appcompat.R.attr.colorPrimary))
            }
            // Le numéro figure déjà dans l'étiquette : on retire « 1. » en tête d'énoncé.
            val text = question.text.replaceFirst(Regex("^\\s*${index + 1}\\s*[.)\\-–]\\s*"), "")
            if (text.isNotBlank()) {
                label(box, text, M.style.TextAppearance_Material3_TitleMedium, context.themeColor(M.attr.colorOnSurface), 17f)
                    .setPadding(0, context.dp(4), 0, context.dp(6))
            }
            for (src in question.images) {
                val image = AspectImageView(context).apply {
                    setImageSize(4, 3)
                    scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
                    background = BlockAdapter.rounded(context, 0xFFFFFFFF.toInt(), 12)
                    clipToOutline = true
                    contentDescription = getString(R.string.image_open)
                    load(Content.imageUri(src)) { crossfade(false) }
                    setOnClickListener {
                        startActivity(Intent(context, ImageActivity::class.java).putExtra(ImageActivity.EXTRA_SRC, src))
                    }
                }
                box.addView(image, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = context.dp(8) })
            }
            question.options.forEachIndexed { optionIndex, option ->
                val check = MaterialCheckBox(context).apply {
                    this.text = option.label
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * Prefs.textScale)
                    isChecked = answers[optionIndex]
                    minHeight = context.dp(48)
                    setPadding(context.dp(4), context.dp(6), context.dp(8), context.dp(6))
                    jumpDrawablesToCurrentState()
                }
                if (validated) {
                    check.isEnabled = false
                    check.setTextColor(context.themeColor(M.attr.colorOnSurface))
                    when {
                        option.correct -> {
                            check.background = BlockAdapter.rounded(context, ContextCompat.getColor(context, R.color.quiz_ok_bg), 10)
                            check.setTextColor(okColor)
                            check.buttonTintList = ColorStateList.valueOf(okColor)
                            check.setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                            check.contentDescription = "${option.label}. ${getString(R.string.quiz_correct)}"
                        }
                        answers[optionIndex] -> {
                            check.background = BlockAdapter.rounded(context, ContextCompat.getColor(context, R.color.quiz_ko_bg), 10)
                            check.setTextColor(koColor)
                            check.buttonTintList = ColorStateList.valueOf(koColor)
                            check.contentDescription = "${option.label}. ${getString(R.string.quiz_wrong)}"
                        }
                    }
                } else {
                    check.setOnCheckedChangeListener { _, isChecked ->
                        answers[optionIndex] = isChecked
                        refreshBottomBar()
                    }
                }
                box.addView(check, LinearLayout.LayoutParams(-1, -2).apply { topMargin = context.dp(2) })
            }
        }
    }

    companion object {
        private const val STATE_SELECTED = "selected"
        private const val STATE_VALIDATED = "validated"
    }
}
