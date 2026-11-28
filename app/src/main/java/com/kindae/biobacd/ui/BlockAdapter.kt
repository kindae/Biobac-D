package com.kindae.biobacd.ui

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.kindae.biobacd.R
import com.kindae.biobacd.data.Block
import com.kindae.biobacd.data.Content
import com.kindae.biobacd.data.Page
import com.kindae.biobacd.data.Prefs
import com.google.android.material.R as M

/** Affiche le contenu d'une leçon, d'un sujet ou d'un corrigé. */
class BlockAdapter(private val page: Page) : RecyclerView.Adapter<BlockAdapter.Holder>() {
    private val blocks = page.blocks
    private val revealed = HashSet<Int>()
    private var scale = Prefs.textScale

    val answerCount = blocks.count { it is Block.Answer }
    val allRevealed: Boolean get() = revealed.size >= answerCount

    fun revealAll(show: Boolean) {
        revealed.clear()
        if (show) blocks.forEachIndexed { index, block -> if (block is Block.Answer) revealed += index }
        notifyDataSetChanged()
    }

    fun revealedPositions(): IntArray = revealed.toIntArray()

    fun restoreRevealed(positions: IntArray?) {
        positions?.forEach { revealed += it }
    }

    fun refreshTextSize() {
        scale = Prefs.textScale
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view)

    override fun getItemCount() = blocks.size + 1

    override fun getItemViewType(position: Int): Int = if (position == 0) HEADER else when (blocks[position - 1]) {
        is Block.Heading -> HEADING
        is Block.Paragraph -> PARAGRAPH
        is Block.Answer -> ANSWER
        is Block.Picture -> PICTURE
        is Block.Table -> TABLE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val context = parent.context
        val side = context.dp(20)
        val view: View = when (viewType) {
            HEADER -> LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(side, context.dp(4), side, context.dp(8))
            }
            HEADING, PARAGRAPH -> TextView(context).apply {
                setTextColor(context.themeColor(M.attr.colorOnSurface))
                setLineSpacing(0f, 1.3f)
            }
            ANSWER -> TextView(context).apply {
                setLineSpacing(0f, 1.3f)
                compoundDrawablePadding = context.dp(10)
                background = rounded(context, context.themeColor(M.attr.colorTertiaryContainer), 14)
                setTextColor(context.themeColor(M.attr.colorOnTertiaryContainer))
                setPadding(context.dp(16), context.dp(12), context.dp(16), context.dp(12))
                isClickable = true
                isFocusable = true
            }
            PICTURE -> FrameLayout(context).apply {
                val image = AspectImageView(context).apply {
                    id = R.id.image
                    contentDescription = context.getString(R.string.image_open)
                    background = rounded(context, 0xFFFFFFFF.toInt(), 12)
                    clipToOutline = true
                    setPadding(context.dp(4), context.dp(4), context.dp(4), context.dp(4))
                    foreground = ContextCompat.getDrawable(context, selectable(context))
                }
                addView(image, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_HORIZONTAL))
            }
            else -> HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = true
                isFillViewport = false
                clipToPadding = false
                setPadding(side, 0, side, 0)
            }
        }
        view.layoutParams = RecyclerView.LayoutParams(-1, -2)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val view = holder.itemView
        val context = view.context
        val side = context.dp(20)
        if (position == 0) {
            bindHeader(view as LinearLayout)
            return
        }
        val index = position - 1
        when (val block = blocks[index]) {
            is Block.Heading -> (view as TextView).apply {
                text = block.text
                typeface = Typeface.DEFAULT_BOLD
                if (block.level == 1) {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f * scale)
                    setTextColor(context.themeColor(androidx.appcompat.R.attr.colorPrimary))
                    setPadding(side, context.dp(22), side, context.dp(6))
                } else {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f * scale)
                    setTextColor(context.themeColor(M.attr.colorOnSurface))
                    setPadding(side, context.dp(14), side, context.dp(4))
                }
            }
            is Block.Paragraph -> (view as TextView).apply {
                text = block.text
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * scale)
                setTypeface(Typeface.DEFAULT, style(block.bold, block.italic))
                setPadding(side, context.dp(6), side, context.dp(6))
            }
            is Block.Answer -> (view as TextView).apply {
                (layoutParams as RecyclerView.LayoutParams).setMargins(side, context.dp(6), side, context.dp(10))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * scale)
                val shown = index in revealed
                if (shown) {
                    text = block.text
                    setTypeface(Typeface.DEFAULT, Typeface.NORMAL)
                    setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0)
                } else {
                    setText(R.string.answer_show)
                    setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                    setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_visibility, 0, 0, 0)
                    compoundDrawableTintList = ColorStateList.valueOf(context.themeColor(M.attr.colorOnTertiaryContainer))
                }
                setOnClickListener {
                    if (!revealed.remove(index)) revealed += index
                    notifyItemChanged(holder.bindingAdapterPosition)
                }
            }
            is Block.Picture -> {
                view.setPadding(side, context.dp(8), side, context.dp(8))
                val image = view.findViewById<AspectImageView>(R.id.image)
                image.setImageSize(block.width, block.height)
                // Les images d'origine étaient pensées pour 2 px par dp : on autorise un léger agrandissement.
                image.maxDisplayWidth = (block.width * context.resources.displayMetrics.density * 0.9f).toInt()
                    .coerceAtLeast(context.dp(160))
                image.load(Content.imageUri(block.src)) { crossfade(false) }
                image.setOnClickListener {
                    context.startActivity(Intent(context, ImageActivity::class.java).putExtra(ImageActivity.EXTRA_SRC, block.src))
                }
            }
            is Block.Table -> bindTable(view as HorizontalScrollView, block)
        }
    }

    private fun bindHeader(box: LinearLayout) {
        val context = box.context
        box.removeAllViews()
        val entry = page.entry
        listOfNotNull(entry.group, entry.subtitle).joinToString(" · ").takeIf { it.isNotEmpty() }?.let { overline ->
            box.addView(TextView(context).apply {
                text = overline
                setTextAppearance(M.style.TextAppearance_Material3_LabelLarge)
                setTextColor(context.themeColor(androidx.appcompat.R.attr.colorPrimary))
            })
        }
        box.addView(TextView(context).apply {
            text = entry.title
            setTextAppearance(M.style.TextAppearance_Material3_HeadlineSmall)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f * scale)
            setTextColor(context.themeColor(M.attr.colorOnSurface))
            setPadding(0, context.dp(2), 0, 0)
        })
        page.tip?.let { tip ->
            box.addView(TextView(context).apply {
                text = "« $tip »"
                setTypeface(Typeface.DEFAULT, Typeface.ITALIC)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f * scale)
                setTextColor(ContextCompat.getColor(context, R.color.tip_fg))
                background = rounded(context, ContextCompat.getColor(context, R.color.tip_bg), 12)
                setPadding(context.dp(14), context.dp(10), context.dp(14), context.dp(10))
            }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = context.dp(12) })
        }
    }

    private fun bindTable(scroll: HorizontalScrollView, block: Block.Table) {
        val context = scroll.context
        scroll.removeAllViews()
        val line = context.themeColor(M.attr.colorOutlineVariant)
        val table = TableLayout(context).apply {
            setBackgroundColor(line)
            setPadding(1, 1, 1, 1)
        }
        for (row in block.rows) {
            val tableRow = TableRow(context)
            row.forEachIndexed { column, cell ->
                val background = when (cell.shade) {
                    2 -> ContextCompat.getColor(context, R.color.table_header)
                    1 -> ContextCompat.getColor(context, R.color.table_stripe)
                    else -> context.themeColor(M.attr.colorSurface)
                }
                val text = TextView(context).apply {
                    text = cell.text
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f * scale)
                    setTypeface(Typeface.DEFAULT, if (cell.bold) Typeface.BOLD else Typeface.NORMAL)
                    setTextColor(context.themeColor(M.attr.colorOnSurface))
                    setBackgroundColor(background)
                    setPadding(context.dp(10), context.dp(8), context.dp(10), context.dp(8))
                }
                val width = context.dp((block.widths.getOrElse(column) { 140 } * 1.15f * scale).toInt())
                tableRow.addView(text, TableRow.LayoutParams(width, -1).apply { setMargins(1, 1, 1, 1) })
            }
            table.addView(tableRow)
        }
        scroll.addView(table)
        (scroll.layoutParams as RecyclerView.LayoutParams).setMargins(0, context.dp(8), 0, context.dp(8))
    }

    private fun style(bold: Boolean, italic: Boolean) = when {
        bold && italic -> Typeface.BOLD_ITALIC
        bold -> Typeface.BOLD
        italic -> Typeface.ITALIC
        else -> Typeface.NORMAL
    }

    companion object {
        private const val HEADER = 0
        private const val HEADING = 1
        private const val PARAGRAPH = 2
        private const val ANSWER = 3
        private const val PICTURE = 4
        private const val TABLE = 5

        fun rounded(context: Context, color: Int, radiusDp: Int) = GradientDrawable().apply {
            setColor(color)
            cornerRadius = context.dp(radiusDp).toFloat()
        }

        fun selectable(context: Context): Int {
            val value = TypedValue()
            context.theme.resolveAttribute(android.R.attr.selectableItemBackground, value, true)
            return value.resourceId
        }
    }
}
