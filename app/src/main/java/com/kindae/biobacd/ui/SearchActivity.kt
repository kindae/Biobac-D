package com.kindae.biobacd.ui

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.appcompat.widget.Toolbar
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.kindae.biobacd.R
import com.kindae.biobacd.data.Content
import com.kindae.biobacd.data.Prefs
import com.kindae.biobacd.data.Section
import com.kindae.biobacd.databinding.ActivityListBinding
import java.util.concurrent.Executors

/** Recherche plein texte, ou liste des favoris (EXTRA_FAVORITES). */
class SearchActivity : BaseActivity() {
    private lateinit var binding: ActivityListBinding
    private val adapter = RowAdapter { startActivity(Nav.intent(this, it)) }
    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private var favoritesMode = false
    private var generation = 0
    private var query = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets(binding.root, binding.appBar, binding.bottomBar)
        favoritesMode = intent.getBooleanExtra(EXTRA_FAVORITES, false)

        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter
        binding.list.limitContentWidth()

        if (favoritesMode) {
            setupToolbar(binding.toolbar, getString(R.string.action_favorites))
        } else {
            setupToolbar(binding.toolbar, null)
            val field = EditText(this).apply {
                setHint(R.string.search_hint)
                background = null
                isSingleLine = true
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                imeOptions = EditorInfo.IME_ACTION_SEARCH
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyLarge)
            }
            binding.toolbar.addView(field, Toolbar.LayoutParams(-1, -2))
            field.doAfterTextChanged { text ->
                query = text?.toString().orEmpty()
                handler.removeCallbacksAndMessages(null)
                handler.postDelayed(::runSearch, 220)
            }
            if (savedInstanceState == null) {
                field.requestFocus()
                field.post {
                    WindowCompat.getInsetsController(window, field).show(WindowInsetsCompat.Type.ime())
                }
            }
            showMessage(getString(R.string.search_empty))
        }
    }

    override fun onResume() {
        super.onResume()
        if (favoritesMode) showFavorites() else if (query.isNotBlank()) adapter.notifyDataSetChanged()
    }

    private fun showFavorites() {
        val favorites = Prefs.favorites
        val entries = Content.allEntries().filter { it.id in favorites }
        adapter.submit(entries.map { Row.Item(it, describe(it.section, it.group)) })
        if (entries.isEmpty()) showMessage(getString(R.string.favorites_empty)) else binding.empty.show(false)
    }

    private fun describe(section: String, group: String?): String =
        listOfNotNull(Section.of(section)?.let { getString(it.title) }, group).joinToString(" · ")

    private fun runSearch() {
        val text = query.trim()
        val current = ++generation
        if (text.length < 2) {
            adapter.submit(emptyList())
            showMessage(getString(R.string.search_empty))
            return
        }
        executor.execute {
            val results = Content.search(text)
            handler.post {
                if (current != generation || isDestroyed) return@post
                adapter.submit(results.map { Row.Item(it.entry, it.snippet ?: describe(it.entry.section, it.entry.group)) })
                binding.list.scrollToPosition(0)
                if (results.isEmpty()) showMessage(getString(R.string.search_none, text)) else binding.empty.show(false)
            }
        }
    }

    private fun showMessage(text: String) {
        binding.empty.text = text
        binding.empty.show(true)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        executor.shutdown()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_FAVORITES = "favorites"
    }
}
