package com.kindae.biobacd

import com.kindae.biobacd.data.Block
import com.kindae.biobacd.data.Content
import com.kindae.biobacd.data.Kind
import com.kindae.biobacd.data.Option
import com.kindae.biobacd.data.Question
import com.kindae.biobacd.data.Quiz
import com.kindae.biobacd.data.Section
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Vérifie l'intégrité du contenu embarqué et la correction des QCM. */
class ContentTest {
    private val assets = File("src/main/assets")
    private val catalog = Content.parseCatalog(File(assets, "content/catalog.json").readText())
    private val pages = catalog.values.associate { entry ->
        entry.id to Content.parsePage(entry, File(assets, "content/pages/${entry.id}.json").readText())
    }

    @Test
    fun everySectionRootExists() {
        for (section in Section.entries) {
            assertNotNull("rubrique ${section.key}", catalog[section.rootId])
        }
    }

    @Test
    fun everyLinkPointsToAnExistingPage() {
        for (page in pages.values) {
            for (target in page.groups.flatMap { it.items } + listOfNotNull(page.nextTarget)) {
                assertNotNull("${page.entry.id} -> $target", catalog[target])
            }
        }
    }

    @Test
    fun noPageIsEmpty() {
        for (page in pages.values) {
            when (page.entry.kind) {
                Kind.INDEX -> assertTrue(page.entry.id, page.groups.sumOf { it.items.size } > 0)
                Kind.QUIZ -> assertTrue(page.entry.id, page.questions.isNotEmpty())
                Kind.PAGE -> assertTrue(page.entry.id, page.blocks.isNotEmpty())
            }
        }
    }

    @Test
    fun everyImageIsBundled() {
        val images = pages.values.flatMap { page ->
            page.blocks.filterIsInstance<Block.Picture>().map { it.src } + page.questions.flatMap { it.images }
        }
        assertTrue(images.isNotEmpty())
        for (name in images) assertTrue(name, File(assets, "img/$name.webp").isFile)
    }

    @Test
    fun everyQuizQuestionHasACorrectAnswer() {
        for (page in pages.values.filter { it.entry.kind == Kind.QUIZ }) {
            assertEquals(page.entry.id, page.entry.questionCount, page.questions.size)
            page.questions.forEachIndexed { index, question ->
                assertTrue("${page.entry.id} question ${index + 1}", question.options.any { it.correct })
            }
        }
    }

    @Test
    fun quizScoringRequiresExactSelection() {
        val question = Question("Q", emptyList(), listOf(Option("A", true), Option("B", false), Option("C", true)))
        assertTrue(Quiz.isCorrect(question, booleanArrayOf(true, false, true)))
        assertFalse(Quiz.isCorrect(question, booleanArrayOf(true, false, false)))
        assertFalse(Quiz.isCorrect(question, booleanArrayOf(true, true, true)))
        assertFalse(Quiz.isCorrect(question, booleanArrayOf(false, false, false)))
        val answers = listOf(booleanArrayOf(true, false, true), booleanArrayOf(false, true, false))
        assertEquals(1, Quiz.score(listOf(question, question), answers))
        assertEquals(10.0, Quiz.noteOn20(1, 2), 0.0)
        assertEquals(13.5, Quiz.noteOn20(2, 3), 0.0)
    }

    @Test
    fun normalizeRemovesAccentsAndCase() {
        assertEquals("genetique humaine", Content.normalize("  Génétique   HUMAINE "))
    }
}
