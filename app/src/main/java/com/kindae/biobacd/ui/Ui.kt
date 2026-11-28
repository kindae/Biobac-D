package com.kindae.biobacd.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.AttrRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import com.kindae.biobacd.R
import com.kindae.biobacd.data.Content
import com.kindae.biobacd.data.Entry
import com.kindae.biobacd.data.Kind
import com.kindae.biobacd.data.Prefs
import com.kindae.biobacd.data.Section

const val EXTRA_ID = "id"

fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

fun Context.themeColor(@AttrRes attr: Int): Int {
    val value = TypedValue()
    theme.resolveAttribute(attr, value, true)
    return if (value.resourceId != 0) ContextCompat.getColor(this, value.resourceId) else value.data
}

/** Pastille colorée derrière l'icône d'une rubrique. */
fun android.widget.ImageView.setSectionIcon(section: Section?, iconRes: Int? = null) {
    val color = ContextCompat.getColor(context, section?.color ?: R.color.section_apropos)
    setImageResource(iconRes ?: section?.icon ?: R.drawable.ic_description)
    imageTintList = ColorStateList.valueOf(color)
    backgroundTintList = ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 36))
}

/** Limite la largeur de lecture sur tablette en centrant le contenu. */
fun RecyclerView.limitContentWidth(maxDp: Int = 720) {
    addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
        if (right - left == oldRight - oldLeft && tag != null) return@addOnLayoutChangeListener
        tag = true
        val extra = ((right - left) - context.dp(maxDp)).coerceAtLeast(0) / 2
        if (paddingLeft != extra || paddingRight != extra) {
            post { setPadding(extra, paddingTop, extra, paddingBottom) }
        }
    }
}

object Nav {
    fun intent(context: Context, entry: Entry): Intent {
        val target = when (entry.kind) {
            Kind.INDEX -> IndexActivity::class.java
            Kind.QUIZ -> QuizActivity::class.java
            Kind.PAGE -> PageActivity::class.java
        }
        return Intent(context, target).putExtra(EXTRA_ID, entry.id)
    }

    fun open(context: Context, id: String) {
        val entry = Content.entry(id)
        if (entry == null) {
            Toast.makeText(context, R.string.page_missing, Toast.LENGTH_SHORT).show()
            return
        }
        context.startActivity(intent(context, entry))
    }

    fun openUrl(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.no_app_found, Toast.LENGTH_SHORT).show()
        }
    }

    fun share(context: Context, text: String) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, context.getString(R.string.action_share)))
    }
}

object Dialogs {
    fun textSize(context: Context, onChanged: () -> Unit) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_text_size, null)
        val sample = view.findViewById<TextView>(R.id.sample)
        val slider = view.findViewById<Slider>(R.id.slider)
        val initial = Prefs.textScale
        fun preview(scale: Float) = sample.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f * scale)
        slider.value = (Math.round(initial * 10) / 10f).coerceIn(0.8f, 1.6f)
        slider.setLabelFormatter { "${Math.round(it * 100)} %" }
        slider.addOnChangeListener { _, value, _ -> preview(value) }
        preview(initial)
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.action_text_size)
            .setView(view)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.ok) { _, _ ->
                if (slider.value != initial) {
                    Prefs.textScale = slider.value
                    onChanged()
                }
            }
            .show()
    }

    fun theme(context: Context) {
        val modes = intArrayOf(
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO,
            AppCompatDelegate.MODE_NIGHT_YES,
        )
        val labels = arrayOf(
            context.getString(R.string.theme_system),
            context.getString(R.string.theme_light),
            context.getString(R.string.theme_dark),
        )
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.action_theme)
            .setSingleChoiceItems(labels, modes.indexOf(Prefs.nightMode).coerceAtLeast(0)) { dialog, which ->
                dialog.dismiss()
                Prefs.nightMode = modes[which]
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}

fun View.show(visible: Boolean) {
    visibility = if (visible) View.VISIBLE else View.GONE
}
