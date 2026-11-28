package com.kindae.biobacd.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.kindae.biobacd.BuildConfig
import com.kindae.biobacd.R
import com.kindae.biobacd.ads.Ads
import com.kindae.biobacd.data.Content
import com.kindae.biobacd.data.Kind
import com.kindae.biobacd.data.Prefs
import com.kindae.biobacd.data.Section
import com.kindae.biobacd.databinding.ActivityHomeBinding
import com.kindae.biobacd.databinding.ItemRowBinding

class HomeActivity : BaseActivity() {
    private lateinit var binding: ActivityHomeBinding
    private val sectionRows = HashMap<Section, ItemRowBinding>()
    private val totals = HashMap<Section, List<String>>()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyInsets(binding.root, binding.appBar, binding.bottomBar)

        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_search -> startActivity(Intent(this, SearchActivity::class.java))
                R.id.action_favorites -> startActivity(
                    Intent(this, SearchActivity::class.java).putExtra(SearchActivity.EXTRA_FAVORITES, true)
                )
                R.id.action_theme -> Dialogs.theme(this)
                R.id.action_text_size -> Dialogs.textSize(this) {}
                R.id.action_privacy -> Ads.showPrivacyOptions(this)
            }
            true
        }

        for (section in Section.tracked) {
            totals[section] = Content.leaves(section.rootId).map { it.id }
        }
        buildSections()

        Ads.start(this) {
            showBanner(binding.adContainer)
            binding.toolbar.menu.findItem(R.id.action_privacy)?.isVisible = Ads.privacyOptionsRequired()
        }
        if (Ads.ready) showBanner(binding.adContainer)
    }

    private fun buildSections() {
        val box = binding.sections
        addLabel(box, R.string.home_learn)
        listOf(Section.COURS, Section.METHODOLOGIE, Section.CONSEILS).forEach { addSection(box, it) }
        addLabel(box, R.string.home_practice)
        listOf(Section.QUESTIONS, Section.QCM, Section.EXERCICES, Section.SUJETS).forEach { addSection(box, it) }
        addLabel(box, R.string.home_more)
        addSection(box, Section.APROPOS)
        addLink(box, R.string.link_whatsapp, R.drawable.ic_open) {
            Nav.openUrl(this, "https://whatsapp.com/channel/0029VaIeMW2CRs1iFq2gpS3I")
        }
        addLink(box, R.string.link_facebook, R.drawable.ic_open) {
            Nav.openUrl(this, "https://www.facebook.com/profile.php?id=61556022333308")
        }
        addLink(box, R.string.link_apps, R.drawable.ic_open) {
            Nav.openUrl(this, "https://play.google.com/store/search?q=pub:Kinda-e")
        }
        addLink(box, R.string.link_rate, R.drawable.ic_star) {
            Nav.openUrl(this, "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}")
        }
        addLink(box, R.string.link_share, R.drawable.ic_share) {
            Nav.share(this, getString(R.string.share_text, BuildConfig.APPLICATION_ID))
        }
    }

    private fun addLabel(parent: LinearLayout, text: Int) {
        parent.addView(TextView(this).apply {
            setText(text)
            setTextAppearance(R.style.SectionLabel)
            setPadding(dp(4), dp(24), dp(4), dp(6))
        })
    }

    private fun newRow(parent: ViewGroup): ItemRowBinding {
        val row = ItemRowBinding.inflate(LayoutInflater.from(this), parent, false)
        (row.root.layoutParams as ViewGroup.MarginLayoutParams).apply {
            marginStart = 0
            marginEnd = 0
        }
        parent.addView(row.root)
        return row
    }

    private fun addSection(parent: LinearLayout, section: Section) {
        val row = newRow(parent)
        row.title.setText(section.title)
        row.subtitle.setText(section.description)
        row.icon.setSectionIcon(section)
        row.card.setOnClickListener { Nav.open(this, section.rootId) }
        sectionRows[section] = row
    }

    private fun addLink(parent: LinearLayout, title: Int, icon: Int, action: () -> Unit) {
        val row = newRow(parent)
        row.title.setText(title)
        row.subtitle.show(false)
        row.icon.setSectionIcon(Section.APROPOS, icon)
        row.trailing.show(false)
        row.card.setOnClickListener { action() }
    }

    override fun onResume() {
        super.onResume()
        val done = Prefs.done
        var doneCount = 0
        var total = 0
        for ((section, ids) in totals) {
            val count = ids.count { it in done }
            doneCount += count
            total += ids.size
            sectionRows[section]?.badge?.apply {
                text = "$count/${ids.size}"
                show(true)
            }
        }
        val percent = if (total == 0) 0 else doneCount * 100 / total
        binding.progress.setProgressCompat(percent, false)
        binding.progressText.text = getString(R.string.home_progress, percent)

        val last = Prefs.lastPage?.let(Content::entry)?.takeIf { it.kind != Kind.INDEX }
        binding.continueCard.show(last != null)
        if (last != null) {
            binding.continueTitle.text = last.displayTitle
            binding.continueButton.setOnClickListener { Nav.open(this, last.id) }
            binding.continueCard.setOnClickListener { Nav.open(this, last.id) }
        }
    }
}
