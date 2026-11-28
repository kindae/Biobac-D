package com.kindae.biobacd.ui

import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.kindae.biobacd.BuildConfig
import com.kindae.biobacd.R
import com.kindae.biobacd.data.Content
import com.kindae.biobacd.data.Kind
import com.kindae.biobacd.data.Page
import com.kindae.biobacd.data.Prefs
import com.kindae.biobacd.data.Section
import com.kindae.biobacd.databinding.ActivityListBinding

/** Lecture d'une leçon, d'un sujet, d'un corrigé ou de questions de cours. */
class PageActivity : BaseActivity() {
    private lateinit var binding: ActivityListBinding
    private var adapter: BlockAdapter? = null
    private lateinit var id: String
    /** Seuls les contenus listés dans un sommaire comptent dans la progression. */
    private var tracked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets(binding.root, binding.appBar, binding.bottomBar)

        id = intent.getStringExtra(EXTRA_ID).orEmpty()
        val page = Content.page(id)
        if (page == null) {
            setupToolbar(binding.toolbar, getString(R.string.app_short))
            binding.empty.setText(R.string.page_missing)
            binding.empty.show(true)
            return
        }
        val entry = page.entry
        val section = Section.of(entry.section)
        tracked = entry.parent?.let(Content::entry)?.kind == Kind.INDEX
        setupToolbar(binding.toolbar, section?.let { getString(it.title) }, entry.label?.takeIf { tracked })
        if (tracked || entry.parent != null) Prefs.lastPage = id

        val blocks = BlockAdapter(page).also { adapter = it }
        blocks.restoreRevealed(savedInstanceState?.getIntArray(STATE_REVEALED))
        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = blocks
        binding.list.limitContentWidth()

        setupMenu(page, blocks)
        setupBottomBar(page)
    }

    private fun setupMenu(page: Page, blocks: BlockAdapter) {
        val menu = binding.toolbar.apply { inflateMenu(R.menu.page) }.menu
        val favorite = menu.findItem(R.id.action_favorite)
        val answers = menu.findItem(R.id.action_answers)
        fun refresh() {
            val isFavorite = Prefs.isFavorite(id)
            favorite.setIcon(if (isFavorite) R.drawable.ic_star else R.drawable.ic_star_border)
            favorite.setTitle(if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add)
            answers.isVisible = blocks.answerCount > 0
            answers.setTitle(if (blocks.allRevealed) R.string.action_hide_all else R.string.action_show_all)
        }
        refresh()
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_favorite -> {
                    val added = Prefs.toggleFavorite(id)
                    Snackbar.make(binding.list, if (added) R.string.favorite_added else R.string.favorite_removed, Snackbar.LENGTH_SHORT)
                        .setAnchorView(binding.bottomBar).show()
                }
                R.id.action_text_size -> Dialogs.textSize(this) { blocks.refreshTextSize() }
                R.id.action_answers -> blocks.revealAll(!blocks.allRevealed)
                R.id.action_share -> Nav.share(
                    this, getString(R.string.share_page_text, page.entry.displayTitle, BuildConfig.APPLICATION_ID)
                )
            }
            refresh()
            true
        }
    }

    private fun setupBottomBar(page: Page) {
        val next = page.nextTarget?.let(Content::entry)
        binding.actions.show(tracked || next != null)
        if (tracked) {
            binding.secondaryButton.show(true)
            binding.secondaryButton.setOnClickListener {
                Prefs.setDone(id, !Prefs.isDone(id))
                refreshDone()
            }
            refreshDone()
            // Arriver en bas de la page marque le contenu comme terminé.
            binding.list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (dy > 0 && !recyclerView.canScrollVertically(1) && !Prefs.isDone(id)) {
                        Prefs.setDone(id, true)
                        refreshDone()
                    }
                }
            })
        }
        if (next != null) {
            binding.primaryButton.show(true)
            binding.primaryButton.setText(R.string.page_see_correction)
            binding.primaryButton.setOnClickListener { startActivity(Nav.intent(this, next)) }
        }
    }

    private fun refreshDone() {
        val done = Prefs.isDone(id)
        binding.secondaryButton.setText(if (done) R.string.page_done else R.string.page_mark_done)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        adapter?.let { outState.putIntArray(STATE_REVEALED, it.revealedPositions()) }
    }

    companion object {
        private const val STATE_REVEALED = "revealed"
    }
}
