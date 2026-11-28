package com.mcorp.biobac

import android.app.Activity
import android.content.Intent
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.android.material.button.MaterialButton
import com.mcorp.biobac.data.Block
import com.mcorp.biobac.data.Content
import com.mcorp.biobac.data.Prefs
import com.mcorp.biobac.data.Section
import com.mcorp.biobac.ui.EXTRA_ID
import com.mcorp.biobac.ui.HomeActivity
import com.mcorp.biobac.ui.IndexActivity
import com.mcorp.biobac.ui.PageActivity
import com.mcorp.biobac.ui.QuizActivity
import com.mcorp.biobac.ui.SearchActivity
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Captures brutes pour la fiche Google Play (1080 x 1920, format 9:16),
 * enregistrées dans app/build/store. Voir store/README.md.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h640dp-xxhdpi")
class StoreScreenshotTest {
    /** Simule un élève qui a déjà bien avancé. */
    @Before
    fun progress() {
        fun leaves(section: Section) = Content.leaves(section.rootId).map { it.id }
        leaves(Section.COURS).take(17).forEach { Prefs.setDone(it, true) }
        leaves(Section.QUESTIONS).take(6).forEach { Prefs.setDone(it, true) }
        leaves(Section.EXERCICES).take(3).forEach { Prefs.setDone(it, true) }
        leaves(Section.SUJETS).take(9).forEach { Prefs.setDone(it, true) }
        leaves(Section.QCM).take(8).forEachIndexed { index, id ->
            Prefs.setDone(id, true)
            Prefs.saveScore(id, (Content.entry(id)!!.questionCount - index % 4).coerceAtLeast(1))
        }
        Prefs.lastPage = "biosynth"
    }

    private fun settle() {
        repeat(8) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(120)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun <T : Activity> launch(type: Class<T>, id: String? = null): T {
        val intent = Intent(ApplicationProvider.getApplicationContext(), type)
        if (id != null) intent.putExtra(EXTRA_ID, id)
        val activity = Robolectric.buildActivity(type, intent).setup().get()
        settle()
        return activity
    }

    private fun Activity.capture(name: String) {
        settle()
        window.decorView.captureRoboImage("build/store/$name.png")
    }

    private fun Activity.list(): RecyclerView = findViewById(R.id.list)

    private fun Activity.scrollTo(position: Int, offsetDp: Int = 0) {
        val offset = (offsetDp * resources.displayMetrics.density).toInt()
        (list().layoutManager as LinearLayoutManager).scrollToPositionWithOffset(position, offset)
        settle()
    }

    private fun <T : View> View.all(type: Class<T>): List<T> = buildList {
        if (type.isInstance(this@all)) add(type.cast(this@all)!!)
        if (this@all is ViewGroup) for (i in 0 until childCount) addAll(getChildAt(i).all(type))
    }

    @Test
    fun home() = launch(HomeActivity::class.java).capture("home")

    @Test
    fun cours() = launch(IndexActivity::class.java, "resumecours").capture("cours")

    /** Ouvre une page et la fait défiler pour que sa première image soit visible. */
    private fun pageWithPicture(id: String, linesAbove: Int): PageActivity {
        val picture = Content.page(id)!!.blocks.indexOfFirst { it is Block.Picture }
        return launch(PageActivity::class.java, id).apply { scrollTo((picture + 1 - linesAbove).coerceAtLeast(0)) }
    }

    @Test
    fun lesson() = pageWithPicture("strecell", 1).capture("lecon")

    @Test
    @Config(qualifiers = "w360dp-h640dp-night-xxhdpi")
    fun lessonNight() = pageWithPicture("acidenucle", 1).capture("lecon_sombre")

    @Test
    fun quiz() {
        val activity = launch(QuizActivity::class.java, "qcm9")
        val boxes = activity.list().all(CheckBox::class.java)
        listOf(0, 2, 4, 6).forEach { boxes.getOrNull(it)?.isChecked = true }
        boxes.forEach { it.jumpDrawablesToCurrentState() }
        activity.capture("qcm")
    }

    @Test
    fun quizResult() {
        val activity = launch(QuizActivity::class.java, "qcm9")
        val page = Content.page("qcm9")!!
        // Répond juste à tout sauf à deux questions, comme un vrai élève.
        val list = activity.list()
        var question = 0
        while (question < page.questions.size) {
            activity.scrollTo(question + 1)
            val boxes = list.findViewHolderForAdapterPosition(question + 1)!!.itemView.all(CheckBox::class.java)
            page.questions[question].options.forEachIndexed { index, option ->
                val wrong = question == 2 || question == 6
                boxes[index].isChecked = if (wrong) index == 0 else option.correct
            }
            question++
        }
        activity.findViewById<MaterialButton>(R.id.primaryButton).performClick()
        settle()
        activity.capture("qcm_resultat")
    }

    @Test
    fun questions() {
        val activity = launch(PageActivity::class.java, "qc2")
        listOf(2, 4).forEach { position ->
            activity.list().findViewHolderForAdapterPosition(position)?.itemView?.performClick()
            settle()
        }
        activity.capture("questions")
    }

    @Test
    fun sujet() = launch(PageActivity::class.java, "suj2").capture("sujet")

    @Test
    fun search() {
        val activity = launch(SearchActivity::class.java)
        activity.window.decorView.all(EditText::class.java).first().setText("mitose")
        // La recherche part après un court délai, puis s'exécute sur un autre fil.
        shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(400))
        repeat(4) { settle() }
        activity.capture("recherche")
    }
}
