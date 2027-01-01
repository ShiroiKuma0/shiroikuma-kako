/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import java.io.File
import java.nio.file.Files

/*
 * The search of the file dialog, without Android and without the screen: the tree under the open directory is walked once
 * and its names kept in memory; every key and every filter narrows that list. How a name and a query are read is
 * KakoTagNames.kt's, which all apps share.
 */

/** The kinds of file a search is narrowed to. The names are stored with the pins: never rename. */
enum class KakoFoundKind(val endings: Set<String> = emptySet()) {
    DIRECTORIES,
    PICTURES(setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif", "svg", "tif", "tiff")),
    VIDEOS(setOf("mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v")),
    AUDIO(setOf("mp3", "flac", "ogg", "opus", "m4a", "wav", "aac", "wma")),
    DOCUMENTS(setOf(
        "pdf", "epub", "mobi", "azw", "azw3", "djvu", "fb2", "cbz", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp", "rtf",
        "txt", "md", "org", "json", "xml", "html", "htm", "csv", "tsv", "yaml", "yml", "ini", "conf", "srt",
    )),
    ARCHIVES(setOf("zip", "7z", "rar", "tar", "gz", "xz", "bz2", "zst")),
    APPS(setOf("apk", "apks", "xapk")),
    OTHER;

    companion object {
        private val byEnding = entries.flatMap { k -> k.endings.map { it to k } }.toMap()
        fun of(name: String, directory: Boolean): KakoFoundKind = if (directory) DIRECTORIES else byEnding[KakoFiles.ending(name)] ?: OTHER
    }
}

/** What is looked for: the text, whether it is a regular expression, and the filters that are on. */
data class KakoSearchSpec(val text: String, val regex: Boolean, val kind: KakoFoundKind? = null, val tags: Set<String> = emptySet(), val untagged: Boolean = false)

/** Tags with the number of names that carry them, the most used first. */
class KakoCounted(val codes: List<Pair<String, Int>> = emptyList(), val years: List<Pair<String, Int>> = emptyList(), val words: List<Pair<String, Int>> = emptyList(), val untagged: Int = 0) {
    constructor(c: KakoTagCounts) : this(KakoTagCounts.sorted(c.codes), KakoTagCounts.sorted(c.years), KakoTagCounts.sorted(c.words), c.untagged)
}

/** What a search found so far. */
class KakoFound(
    /** By directory, below the searched one: its path ("" for the searched one itself) and what was found in it. */
    val groups: List<Pair<String, List<KakoFiles.Entry>>>,
    val count: Int, val total: Int, val done: Boolean,
    /** Why nothing can be found: a regular expression that cannot be read. */
    val error: String?,
    /** Counted before the kind narrows: the shares of the kinds. */
    val kinds: Map<KakoFoundKind, Int>,
    /** The tags of what was found, and of every name that was looked at. */
    val tags: KakoCounted, val all: KakoCounted,
)

/** The names under [root], walked once. [walk] fills it on one thread, [Finder] reads it on another. */
class KakoFileTree(private val root: File, private val hidden: Boolean) {
    private class Name(val dir: String, val name: String, val directory: Boolean) { var entry: KakoFiles.Entry? = null }

    private val names = ArrayList<Name>()
    private val counts = KakoTagCounts()
    private var done = false

    /** From the open directory outwards, so that what lies near is found first. A link is not followed: it may lead round in a ring. */
    fun walk(go: () -> Boolean) {
        val open = ArrayDeque(listOf(""))
        while (open.isNotEmpty() && go()) {
            val dir = open.removeFirst()
            val here = (if (dir.isEmpty()) root else File(root, dir)).listFiles() ?: continue
            val some = here.filter { hidden || !it.name.startsWith(".") }.map { Name(dir, it.name, it.isDirectory) }
            some.forEach { n -> if (n.directory) path(n).let { p -> if (!Files.isSymbolicLink(File(root, p).toPath())) open.addLast(p) } }
            synchronized(names) { names += some; some.forEach { if (KakoTags.SEPARATOR in it.name) counts.add(KakoTagName.split(it.name), true) } }
        }
        synchronized(names) { done = true }
    }

    private fun path(n: Name) = if (n.dir.isEmpty()) n.name else n.dir + "/" + n.name

    /** One search over the tree, taken up again with [more] as long as the walk brings names. */
    inner class Finder(private val spec: KakoSearchSpec, list: List<KakoTag>, private val order: KakoFiles.Order) {
        private val query = KakoTagQuery.parse(spec.text, spec.regex, list)
        private val tags = spec.tags.map(KakoTags::fold)
        private var seen = 0
        private val found = LinkedHashMap<String, ArrayList<KakoFiles.Entry>>()
        private var count = 0
        private val kinds = HashMap<KakoFoundKind, Int>()
        private val foundTags = KakoTagCounts()

        /** Looks at the names that came since the last time; null where [go] says to stop. */
        fun more(go: () -> Boolean): KakoFound? {
            val fresh: List<Name>; val end: Boolean; val all: KakoCounted
            synchronized(names) { fresh = names.subList(seen, names.size).toList(); end = done; all = KakoCounted(counts) }
            fresh.forEachIndexed { i, n ->
                if (i and 0xFF == 0 && !go()) return null
                look(n)
            }
            seen += fresh.size
            val groups = found.entries.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.key }).map { (dir, e) -> dir to KakoFiles.sorted(e, order) }
            return if (go()) KakoFound(groups, count, seen, end, query.error, kinds.toMap(), KakoCounted(foundTags), all) else null
        }

        private fun look(n: Name) {
            if (!query.matchesName(n.name)) return
            val facts = KakoNameFacts(n.name)
            if (spec.untagged && facts.parts.tags.isNotEmpty() || !tags.all { facts.hasTag(it) }) return
            val kind = KakoFoundKind.of(n.name, n.directory)
            kinds[kind] = (kinds[kind] ?: 0) + 1
            if (spec.kind != null && spec.kind != kind) return
            val e = n.entry ?: path(n).let { p -> val f = File(root, p); KakoFiles.Entry(n.name, n.directory, p) { (if (n.directory) 0 else f.length()) to f.lastModified() } }.also { n.entry = it }
            found.getOrPut(n.dir) { ArrayList() } += e
            count++
            foundTags.add(facts.parts, true)
        }
    }
}

/** The text of a search as it is changed by the pills, the suggestions and the panel of the tags. */
object KakoSearchText {
    // the sign as KakoTagQuery reads it
    private val DIVIDE = Regex("(?:^|\\s)--(?:\\s|$)")
    private val BREAKS = Regex("[\\s,、\u3000]+")

    /** Where the tag part begins, its " -- " included; -1 without one. */
    fun tagsFrom(text: String): Int = DIVIDE.findAll(text).lastOrNull()?.range?.first ?: -1

    private fun before(text: String): String = tagsFrom(text).let { if (it < 0) text else text.substring(0, it) }.trim()
    private fun terms(text: String): List<String> = DIVIDE.findAll(text).lastOrNull()?.let { m -> text.substring(m.range.last + 1).split(BREAKS).filter { it.isNotEmpty() } }.orEmpty()
    private fun build(base: String, terms: List<String>) = (if (base.isEmpty()) "-- " else "$base -- ") + terms.joinToString("") { "$it " }

    fun toTags(text: String): String = if (tagsFrom(text) >= 0) text else build(text.trim(), emptyList())
    /** Without the tags; where nothing stands before them, what was typed as a tag is the name. */
    fun toName(text: String): String = before(text).ifEmpty { terms(text).joinToString(" ") }

    /** The word being typed at the end of the tag part; null outside of it. */
    fun word(text: String): String? = DIVIDE.findAll(text).lastOrNull()?.let { m -> text.substring(m.range.last + 1).split(BREAKS).last().substringAfterLast('|').removePrefix("-") }

    fun completed(text: String, tag: String): String = text.dropLast(word(text)?.length ?: 0).let { if (it.endsWith("--")) "$it " else it } + "$tag "

    private fun means(term: String, tag: String, list: List<KakoTag>) = KakoTags.fold(term).let { it == KakoTags.fold(tag) || !KakoTags.isCode(tag) && it in KakoTagList.forms(list, tag) }

    /** Whether the search asks for [tag]: as it is, by another word of the list, or as one of several. */
    fun has(text: String, tag: String, list: List<KakoTag>): Boolean = terms(text).any { t -> !t.startsWith("-") && t.split('|').any { means(it, tag, list) } }

    /** [tag] added to the search, or taken out of it. */
    fun toggled(text: String, tag: String, list: List<KakoTag>): String {
        val had = has(text, tag, list)
        val rest = terms(text).mapNotNull { t ->
            val out = t.startsWith("-")
            t.removePrefix("-").split('|').filterNot { means(it, tag, list) }.filter { it.isNotEmpty() }.joinToString("|").ifEmpty { null }?.let { if (out) "-$it" else it }
        }
        return build(before(text), if (had) rest else rest + tag)
    }

    /** One tag that is offered: how it is written, another word for it, how many names carry it. */
    class Offer(val tag: String, val also: String, val count: Int)

    private fun offer(tag: String, count: Int, list: List<KakoTag>) = Offer(tag, list.firstOrNull { it.name == tag }?.also?.firstOrNull().orEmpty(), count)

    /** The tags that begin with the word being typed, the most used first; with nothing typed the most used ones. */
    fun offers(text: String, all: KakoCounted, list: List<KakoTag>, most: Int = 24): List<Offer> {
        val word = KakoTags.fold(word(text) ?: return emptyList())
        val counted = (all.words + all.codes + all.years).toMap()
        val names = LinkedHashSet<String>().apply { addAll(counted.keys); if (word.isNotEmpty()) list.forEach { add(it.name) } }
        val byName = list.associateBy { it.name }
        return names.asSequence().filter { n -> word.isEmpty() || KakoTags.fold(n).trimStart('[', '(').startsWith(word) || KakoTags.fold(n).startsWith(word) || byName[n]?.also.orEmpty().any { KakoTags.fold(it).startsWith(word) } }
            .filter { word.isNotEmpty() || !has(text, it, list) }.map { offer(it, counted[it] ?: 0, list) }.sortedByDescending { it.count }.take(most).toList()
    }

    /** Every tag for the panel: the groups of the list by their names, then what the list does not have. */
    class Panel(val chosen: List<Offer>, val groups: List<Pair<String, List<Offer>>>, val codes: List<Offer>, val years: List<Offer>, val unlisted: List<Offer>)

    fun panel(text: String, all: KakoCounted, list: List<KakoTag>): Panel {
        val words = all.words.toMap(); val listed = list.map { it.name }.toSet()
        // a sub-tag is counted for its head: a head the list does not have either stands for itself
        val chosen = terms(text).filter { !it.startsWith("-") }.flatMap { it.split('|') }.filter { it.isNotEmpty() }
            .map { t -> list.firstOrNull { means(t, it.name, list) }?.name ?: (all.words + all.codes + all.years).firstOrNull { KakoTags.fold(it.first) == KakoTags.fold(t) }?.first ?: t }.distinct()
        val counted = words + all.codes + all.years
        return Panel(
            chosen.map { offer(it, counted[it] ?: 0, list) }, list.groupBy { it.group }.map { (g, of) -> g to of.map { offer(it.name, words[it.name] ?: 0, list) } },
            all.codes.map { offer(it.first, it.second, list) }, all.years.map { offer(it.first, it.second, list) }, all.words.filter { it.first !in listed }.map { offer(it.first, it.second, list) },
        )
    }
}
