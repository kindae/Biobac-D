package com.kindae.biobacd.data

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.kindae.biobacd.R

/** Rubriques affichées sur l'accueil ; rootId est l'écran ouvert. */
enum class Section(
    val key: String,
    val rootId: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    @DrawableRes val icon: Int,
    @ColorRes val color: Int,
) {
    COURS("cours", "resumecours", R.string.section_cours, R.string.section_cours_desc, R.drawable.ic_book, R.color.section_cours),
    QUESTIONS("questions", "question", R.string.section_questions, R.string.section_questions_desc, R.drawable.ic_help, R.color.section_questions),
    QCM("qcm", "qcm", R.string.section_qcm, R.string.section_qcm_desc, R.drawable.ic_check_box, R.color.section_qcm),
    EXERCICES("exercices", "exo", R.string.section_exercices, R.string.section_exercices_desc, R.drawable.ic_edit, R.color.section_exercices),
    SUJETS("sujets", "ques2", R.string.section_sujets, R.string.section_sujets_desc, R.drawable.ic_description, R.color.section_sujets),
    METHODOLOGIE("methodologie", "quest", R.string.section_methodologie, R.string.section_methodologie_desc, R.drawable.ic_school, R.color.section_methodologie),
    CONSEILS("conseils", "qc19", R.string.section_conseils, R.string.section_conseils_desc, R.drawable.ic_lightbulb, R.color.section_conseils),
    APROPOS("apropos", "quisomnous", R.string.section_apropos, R.string.section_apropos_desc, R.drawable.ic_info, R.color.section_apropos);

    companion object {
        fun of(key: String?): Section? = entries.firstOrNull { it.key == key }
        fun ofRoot(id: String): Section? = entries.firstOrNull { it.rootId == id }
        /** Rubriques dont la progression est suivie. */
        val tracked = listOf(COURS, QUESTIONS, QCM, EXERCICES, SUJETS)
    }
}
