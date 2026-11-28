package com.kindae.biobacd.ui

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.gms.ads.AdView
import com.google.android.material.appbar.MaterialToolbar
import com.kindae.biobacd.ads.Ads

/** Base commune : affichage bord à bord (obligatoire depuis Android 15) et bannière. */
abstract class BaseActivity : AppCompatActivity() {
    private var banner: AdView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
    }

    /** Applique les marges système : barre d'état en haut, barre de navigation en bas. */
    protected fun applyInsets(root: View, appBar: View, bottomBar: View) {
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()
            )
            root.updatePadding(left = bars.left, right = bars.right)
            appBar.updatePadding(top = bars.top)
            bottomBar.updatePadding(bottom = bars.bottom)
            insets
        }
    }

    protected fun setupToolbar(toolbar: MaterialToolbar, title: CharSequence?, subtitle: CharSequence? = null) {
        toolbar.title = title
        toolbar.subtitle = subtitle
        toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material)
        toolbar.setNavigationContentDescription(androidx.appcompat.R.string.abc_action_bar_up_description)
        toolbar.setNavigationOnClickListener { finish() }
    }

    protected fun showBanner(container: ViewGroup) {
        if (banner == null) banner = Ads.banner(this, container)
    }

    override fun onResume() {
        super.onResume()
        banner?.resume()
    }

    override fun onPause() {
        banner?.pause()
        super.onPause()
    }

    override fun onDestroy() {
        banner?.destroy()
        banner = null
        super.onDestroy()
    }
}
