package com.kindae.biobacd.ui

import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.kindae.biobacd.R
import com.kindae.biobacd.data.Entry
import com.kindae.biobacd.data.Kind
import com.kindae.biobacd.data.Prefs
import com.kindae.biobacd.data.Section
import com.kindae.biobacd.databinding.ItemRowBinding

sealed interface Row {
    data class Progress(val done: Int, val total: Int) : Row
    data class Header(val title: String) : Row
    data class Item(val entry: Entry, val detail: String? = null) : Row
}

/** Liste d'écrans : sommaires, favoris et résultats de recherche. */
class RowAdapter(private val onClick: (Entry) -> Unit) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var rows: List<Row> = emptyList()

    fun submit(newRows: List<Row>) {
        rows = newRows
        notifyDataSetChanged()
    }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) = when (rows[position]) {
        is Row.Progress -> 0
        is Row.Header -> 1
        is Row.Item -> 2
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val context = parent.context
        return when (viewType) {
            0 -> {
                val box = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = RecyclerView.LayoutParams(-1, -2)
                    setPadding(context.dp(20), context.dp(8), context.dp(20), context.dp(8))
                }
                val bar = LinearProgressIndicator(context).apply {
                    trackThickness = context.dp(8)
                    trackCornerRadius = context.dp(4)
                    max = 100
                }
                val label = TextView(context).apply {
                    setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_LabelLarge)
                    setTextColor(context.themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant))
                    setPadding(0, context.dp(6), 0, 0)
                }
                box.addView(bar, LinearLayout.LayoutParams(-1, -2))
                box.addView(label)
                ProgressHolder(box, bar, label)
            }
            1 -> HeaderHolder(TextView(context).apply {
                layoutParams = RecyclerView.LayoutParams(-1, -2)
                setTextAppearance(R.style.SectionLabel)
                gravity = Gravity.START
                setPadding(context.dp(20), context.dp(20), context.dp(20), context.dp(6))
            })
            else -> ItemHolder(ItemRowBinding.inflate(LayoutInflater.from(context), parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.Progress -> (holder as ProgressHolder).apply {
                bar.setProgressCompat(if (row.total == 0) 0 else row.done * 100 / row.total, false)
                label.text = label.context.getString(R.string.index_progress, row.done, row.total)
            }
            is Row.Header -> ((holder as HeaderHolder).itemView as TextView).text = row.title
            is Row.Item -> (holder as ItemHolder).bind(row)
        }
    }

    private class ProgressHolder(view: View, val bar: LinearProgressIndicator, val label: TextView) : RecyclerView.ViewHolder(view)
    private class HeaderHolder(view: View) : RecyclerView.ViewHolder(view)

    private inner class ItemHolder(val binding: ItemRowBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: Row.Item) = with(binding) {
            val context = root.context
            val entry = row.entry
            val section = Section.of(entry.section)
            val done = Prefs.isDone(entry.id)
            title.text = entry.displayTitle
            icon.setSectionIcon(section, if (done) R.drawable.ic_check_circle else null)

            var detail = row.detail
            var badgeText: String? = null
            if (entry.kind == Kind.QUIZ) {
                val best = Prefs.bestScore(entry.id)
                if (best >= 0) badgeText = context.getString(R.string.quiz_score, best, entry.questionCount)
                if (detail == null) detail = context.getString(R.string.item_questions, entry.questionCount)
            }
            subtitle.text = detail
            subtitle.show(!detail.isNullOrEmpty())
            badge.text = badgeText
            badge.show(badgeText != null)
            card.contentDescription = listOfNotNull(
                entry.displayTitle, detail, if (done) context.getString(R.string.item_done) else null,
            ).joinToString(". ")
            card.setOnClickListener { onClick(entry) }
        }
    }
}
