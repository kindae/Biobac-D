package com.kindae.biobacd.data

/** Métadonnées d'un écran (issues de catalog.json). */
data class Entry(
    val id: String,
    val title: String,
    val subtitle: String?,
    val kind: Kind,
    val section: String,
    val parent: String?,
    val label: String?,
    val group: String?,
    val questionCount: Int,
) {
    /** Libellé affiché dans les listes : celui du sommaire s'il existe. */
    val displayTitle: String get() = label ?: title
}

enum class Kind { INDEX, PAGE, QUIZ }

sealed interface Block {
    data class Heading(val level: Int, val text: String) : Block
    data class Paragraph(val text: String, val bold: Boolean, val italic: Boolean) : Block
    data class Answer(val text: String) : Block
    data class Picture(val src: String, val width: Int, val height: Int) : Block
    data class Table(val widths: List<Int>, val rows: List<List<Cell>>) : Block
}

data class Cell(val text: String, val bold: Boolean, val shade: Int)

data class Option(val label: String, val correct: Boolean)

data class Question(val text: String, val images: List<String>, val options: List<Option>)

data class Group(val title: String, val items: List<String>)

data class Page(
    val entry: Entry,
    val tip: String?,
    val blocks: List<Block>,
    val questions: List<Question>,
    val groups: List<Group>,
    val nextLabel: String?,
    val nextTarget: String?,
)
