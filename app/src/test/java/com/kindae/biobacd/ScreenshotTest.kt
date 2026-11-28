package com.kindae.biobacd

import android.app.Activity
import android.content.Intent
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.android.material.button.MaterialButton
import com.kindae.biobacd.data.Prefs
import com.kindae.biobacd.ui.EXTRA_ID
import com.kindae.biobacd.ui.HomeActivity
import com.kindae.biobacd.ui.IndexActivity
import com.kindae.biobacd.ui.PageActivity
import com.kindae.biobacd.ui.QuizActivity
import com.kindae.biobacd.ui.SearchActivity
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Ouvre chaque écran et enregistre une capture dans build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenshotTest {
    private fun settle() {
        repeat(8) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(120)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun <T : Activity> launch(type: Class<T>, id: String? = null, extras: Intent.() -> Unit = {}): T {
        val intent = Intent(ApplicationProvider.getApplicationContext(), type).apply {
            if (id != null) putExtra(EXTRA_ID, id)
            extras()
        }
        val activity = Robolectric.buildActivity(type, intent).setup().get()
        settle()
        return activity
    }

    private fun Activity.capture(name: String) {
        settle()
        window.decorView.captureRoboImage("build/screenshots/$name.png")
    }

    private fun <T : View> View.all(type: Class<T>): List<T> = buildList {
        if (type.isInstance(this@all)) add(type.cast(this@all)!!)
        if (this@all is ViewGroup) for (i in 0 until childCount) addAll(getChildAt(i).all(type))
    }

    @Test
    fun home() {
        Prefs.setDone("sn1", true)
        Prefs.lastPage = "sn1"
        launch(HomeActivity::class.java).capture("01_home")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xxhdpi")
    fun homeNight() = launch(HomeActivity::class.java).capture("02_home_night")

    @Test
    fun index() {
        Prefs.setDone("couintro", true)
        launch(IndexActivity::class.java, "resumecours").capture("03_index_cours")
        launch(IndexActivity::class.java, "ques2").capture("04_index_sujets")
    }

    @Test
    fun lesson() {
        val activity = launch(PageActivity::class.java, "sn1")
        activity.capture("05_lesson")
        val list = activity.findViewById<RecyclerView>(R.id.list)
        assertTrue(list.adapter!!.itemCount > 3)
        launch(PageActivity::class.java, "acidenucle").apply {
            findViewById<RecyclerView>(R.id.list).scrollToPosition(26)
            capture("06_lesson_table")
        }
        launch(PageActivity::class.java, "suj2").capture("07_sujet")
    }

    @Test
    @Config(qualifiers = "w411dp-h891dp-night-xxhdpi")
    fun lessonNight() = launch(PageActivity::class.java, "strecell").capture("08_lesson_night")

    @Test
    fun questions() {
        val activity = launch(PageActivity::class.java, "qc2")
        activity.capture("09_questions")
        val list = activity.findViewById<RecyclerView>(R.id.list)
        list.getChildAt(2).performClick()
        activity.capture("10_questions_revealed")
    }

    @Test
    fun quiz() {
        val activity = launch(QuizActivity::class.java, "qcm9")
        val list = activity.findViewById<RecyclerView>(R.id.list)
        list.all(CheckBox::class.java).filterIndexed { index, _ -> index % 3 == 0 }.forEach { it.isChecked = true }
        activity.capture("11_quiz")
        activity.findViewById<MaterialButton>(R.id.primaryButton).performClick()
        settle()
        // Validation partielle : une boîte de dialogue demande confirmation.
        org.robolectric.shadows.ShadowDialog.getLatestDialog()?.let { dialog ->
            (dialog as androidx.appcompat.app.AlertDialog).getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick()
        }
        activity.capture("12_quiz_result")
        assertTrue(Prefs.bestScore("qcm9") >= 0)
        list.scrollToPosition(2)
        activity.capture("13_quiz_correction")
    }

    @Test
    fun searchAndFavorites() {
        Prefs.toggleFavorite("sn1")
        launch(SearchActivity::class.java) { putExtra(SearchActivity.EXTRA_FAVORITES, true) }.capture("14_favorites")
        val results = com.kindae.biobacd.data.Content.search("mitose")
        assertTrue(results.isNotEmpty())
    }

    @Test
    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    fun tablet() = launch(PageActivity::class.java, "sn1").capture("15_tablet")
}
