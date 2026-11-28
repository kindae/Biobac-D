package com.mcorp.biobac.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.text.Normalizer

/** Accès au contenu embarqué dans assets/content. */
object Content {
    private lateinit var appContext: Context
    private var entries: Map<String, Entry> = emptyMap()
    @Volatile private var searchIndex: Map<String, SearchText>? = null

    fun init(context: Context) {
        if (entries.isNotEmpty()) return
        appContext = context.applicationContext
        entries = parseCatalog(read("content/catalog.json"))
    }

    fun entry(id: String): Entry? = entries[id]

    fun allEntries(): Collection<Entry> = entries.values

    fun page(id: String): Page? {
        val entry = entries[id] ?: return null
        return runCatching { parsePage(entry, read("content/pages/$id.json")) }.getOrNull()
    }

    /** Écrans de contenu (hors sommaires) accessibles depuis un sommaire. */
    fun leaves(indexId: String): List<Entry> =
        page(indexId)?.groups.orEmpty().flatMap { it.items }.mapNotNull { entries[it] }

    fun imageUri(name: String) = "file:///android_asset/img/$name.webp"

    /** Recherche plein texte ; à appeler hors du thread principal. */
    fun search(query: String, limit: Int = 60): List<SearchResult> {
        val words = normalize(query).split(' ').filter { it.length >= 2 }
        if (words.isEmpty()) return emptyList()
        val index = searchIndex ?: loadSearchIndex().also { searchIndex = it }
        val results = ArrayList<SearchResult>()
        for (entry in entries.values) {
            if (entry.kind == Kind.INDEX) continue
            val title = normalize(entry.displayTitle + " " + entry.title + " " + (entry.group ?: ""))
            val text = index[entry.id]
            val body = text?.folded.orEmpty()
            if (!words.all { title.contains(it) || body.contains(it) }) continue
            val inTitle = words.count { title.contains(it) }
            val position = body.indexOf(words.first())
            val snippet = if (text != null && position >= 0) snippet(text.original, position) else null
            results += SearchResult(entry, snippet, inTitle * 1000 + minOf(occurrences(body, words.first()), 999))
        }
        return results.sortedByDescending { it.score }.take(limit)
    }

    private fun occurrences(text: String, word: String): Int {
        var count = 0
        var from = text.indexOf(word)
        while (from >= 0) {
            count++
            from = text.indexOf(word, from + word.length)
        }
        return count
    }

    private fun snippet(body: String, position: Int): String {
        var start = (position - 40).coerceAtLeast(0)
        if (start > 0) start = body.indexOf(' ', start).let { if (it in 0 until position) it + 1 else start }
        val end = (position + 110).coerceAtMost(body.length)
        return (if (start > 0) "… " else "") + body.substring(start, end) + (if (end < body.length) " …" else "")
    }

    private fun loadSearchIndex(): Map<String, SearchText> {
        val json = JSONObject(read("content/search.json"))
        val map = HashMap<String, SearchText>(json.length() * 2)
        for (key in json.keys()) {
            val original = json.getString(key)
            map[key] = SearchText(original, fold(original))
        }
        return map
    }

    private fun read(path: String): String =
        appContext.assets.open(path).use(InputStream::readBytes).toString(Charsets.UTF_8)

    // --- Analyse JSON (fonctions pures, testées unitairement) ---------------

    /**
     * Minuscules sans accents, caractère par caractère : le résultat garde la
     * même longueur, donc une position trouvée dedans vaut pour le texte d'origine.
     */
    fun fold(text: String): String {
        val out = CharArray(text.length)
        for (i in text.indices) {
            val c = text[i]
            out[i] = if (c.code < 128) c.lowercaseChar()
            else Normalizer.normalize(c.toString(), Normalizer.Form.NFD)[0].lowercaseChar()
        }
        return String(out)
    }

    fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun parseCatalog(json: String): Map<String, Entry> {
        val array = JSONArray(json)
        val map = LinkedHashMap<String, Entry>(array.length() * 2)
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val entry = Entry(
                id = o.getString("id"),
                title = o.getString("title"),
                subtitle = o.optStringOrNull("subtitle"),
                kind = when (o.getString("kind")) {
                    "index" -> Kind.INDEX
                    "quiz" -> Kind.QUIZ
                    else -> Kind.PAGE
                },
                section = o.optString("section"),
                parent = o.optStringOrNull("parent"),
                label = o.optStringOrNull("label"),
                group = o.optStringOrNull("group"),
                questionCount = o.optInt("count"),
            )
            map[entry.id] = entry
        }
        return map
    }

    fun parsePage(entry: Entry, json: String): Page {
        val o = JSONObject(json)
        val next = o.optJSONObject("next")
        return Page(
            entry = entry,
            tip = o.optStringOrNull("tip"),
            blocks = o.optJSONArray("blocks").objects().mapNotNull(::parseBlock),
            questions = o.optJSONArray("questions").objects().map { q ->
                Question(
                    text = q.optString("text"),
                    images = q.optJSONArray("images").strings(),
                    options = q.getJSONArray("options").objects().map {
                        Option(it.getString("label"), it.optBoolean("ok"))
                    },
                )
            },
            groups = o.optJSONArray("groups").objects().map { g ->
                Group(g.optString("title"), g.getJSONArray("items").objects().map { it.getString("target") })
            },
            nextLabel = next?.optStringOrNull("label"),
            nextTarget = next?.optStringOrNull("target"),
        )
    }

    private fun parseBlock(o: JSONObject): Block? = when (o.getString("t")) {
        "h" -> Block.Heading(o.optInt("level", 2), o.getString("text"))
        "p" -> Block.Paragraph(o.getString("text"), o.optBoolean("b"), o.optBoolean("i"))
        "answer" -> Block.Answer(o.getString("text"))
        "img" -> Block.Picture(o.getString("src"), o.optInt("w", 4), o.optInt("h", 3))
        "table" -> Block.Table(
            widths = o.getJSONArray("widths").let { w -> List(w.length()) { w.getInt(it) } },
            rows = o.getJSONArray("rows").let { rows ->
                List(rows.length()) { r ->
                    rows.getJSONArray(r).objects().map { Cell(it.optString("text"), it.optBoolean("b"), it.optInt("shade")) }
                }
            },
        )
        else -> null
    }

    private fun JSONObject.optStringOrNull(name: String): String? =
        if (has(name) && !isNull(name)) getString(name).takeIf { it.isNotBlank() } else null

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else List(length()) { getJSONObject(it) }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else List(length()) { getString(it) }
}

/** Texte d'un écran pour la recherche : tel qu'écrit, et replié (minuscules sans accents). */
class SearchText(val original: String, val folded: String)

data class SearchResult(val entry: Entry, val snippet: String?, val score: Int)
