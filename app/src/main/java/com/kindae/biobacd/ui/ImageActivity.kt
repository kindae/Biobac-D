package com.kindae.biobacd.ui

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import android.view.ViewGroup
import coil.load
import com.kindae.biobacd.data.Content
import com.kindae.biobacd.databinding.ActivityImageBinding

/** Visionneuse plein écran pour agrandir les schémas. */
class ImageActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(0),
            navigationBarStyle = SystemBarStyle.dark(0),
        )
        super.onCreate(savedInstanceState)
        val binding = ActivityImageBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val margin = (8 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            binding.close.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                topMargin = bars.top + margin
                leftMargin = bars.left + margin
            }
            insets
        }
        binding.close.setOnClickListener { finish() }
        binding.image.setBackgroundColor(0xFFFFFFFF.toInt())
        intent.getStringExtra(EXTRA_SRC)?.let { binding.image.load(Content.imageUri(it)) { crossfade(false) } }
    }

    companion object {
        const val EXTRA_SRC = "src"
    }
}
