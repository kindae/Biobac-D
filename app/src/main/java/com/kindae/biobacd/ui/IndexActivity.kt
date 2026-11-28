package com.kindae.biobacd.ui

import android.content.Intent
import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import com.kindae.biobacd.R
import com.kindae.biobacd.ads.Ads
import com.kindae.biobacd.data.Content
import com.kindae.biobacd.data.Page
import com.kindae.biobacd.data.Prefs
import com.kindae.biobacd.data.Section
import com.kindae.biobacd.databinding.ActivityListBinding

/** Sommaire d'une rubrique : chapitres et leçons, avec la progression. */
class IndexActivity : BaseActivity() {
    private lateinit var binding: ActivityListBinding
    private var page: Page? = null
    private val adapter = RowAdapter { entry ->
        Ads.beforeOpening(this) { startActivity(Nav.intent(this, entry)) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets(binding.root, binding.appBar, binding.bottomBar)

        val id = intent.getStringExtra(EXTRA_ID).orEmpty()
        page = Content.page(id)
        val section = Section.ofRoot(id)
        setupToolbar(binding.toolbar, section?.let { getString(it.title) } ?: page?.entry?.title)
        binding.toolbar.inflateMenu(R.menu.index)
        binding.toolbar.setOnMenuItemClickListener {
            startActivity(Intent(this, SearchActivity::class.java))
            true
        }
        binding.list.layoutManager = LinearLayoutManager(this)
        binding.list.adapter = adapter
        binding.list.limitContentWidth()
        if (page == null) {
            binding.empty.setText(R.string.page_missing)
            binding.empty.show(true)
        }
        if (Ads.ready) showBanner(binding.adContainer)
    }

    override fun onResume() {
        super.onResume()
        val page = page ?: return
        val rows = ArrayList<Row>()
        val all = page.groups.flatMap { it.items }
        rows += Row.Progress(all.count(Prefs::isDone), all.size)
        for (group in page.groups) {
            if (group.title.isNotBlank()) rows += Row.Header(group.title)
            group.items.mapNotNull(Content::entry).forEach { rows += Row.Item(it) }
        }
        adapter.submit(rows)
    }
}
