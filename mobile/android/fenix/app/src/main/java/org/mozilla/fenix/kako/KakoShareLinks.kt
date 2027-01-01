/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.app.Activity
import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.text.TextUtils
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.fenix.R
import java.io.File

/**
 * What was changed on a pill of the share dialog in its editor, only what differs from the pill by
 * itself. [icon] is a key of [KAKO_SHARE_GLYPHS]; a [picture], an app's icon or one from a file, stands
 * before it.
 */
internal data class KakoShareEdit(
    val name: String?,
    val icon: String?,
    val picture: KakoSharePicture?,
    val color: Int?,
    val frame: Boolean,
    val text: Boolean,
) {
    val changed: Boolean get() = name != null || icon != null || picture != null || color != null
}

/**
 * What the share dialog remembers — the order, the hidden pills, the edits, the direct targets — and the way to
 * a direct target: a place inside another app, such as one paired device of 魔法絨毯. The contract
 * between the 白い熊 apps is written down in 書類管理's skui/SkShareDestination.kt: an app that answers
 * [ACTION_PICK] lets one of its destinations be chosen and gives back an opaque text, which goes with
 * every later share. Kept in the theme's preferences, so that it travels in the export.
 */
object KakoShareLinks {
    private const val ACTION_PICK = "shiroikuma.action.PICK_SHARE_DESTINATION"
    private const val ACTION_SEND_TO = "shiroikuma.action.SEND_TO_DESTINATION"
    private const val EXTRA_DESTINATION = "shiroikuma.extra.SHARE_DESTINATION"
    private const val EXTRA_LABEL = "shiroikuma.extra.SHARE_DESTINATION_LABEL"
    private const val EXTRA_ICON = "shiroikuma.extra.SHARE_DESTINATION_ICON"
    private const val EXTRA_PROTECTED = "shiroikuma.extra.SHARE_DESTINATION_PROTECTED"

    /** The mark of a window for [ACTION_SEND_TO] that takes a text as it is; the type of its filter does not tell. */
    private const val TAKES_TEXT = "shiroikuma.share.TEXT"

    private const val ORDER = "kako_share_order"
    private const val HIDDEN = "kako_share_hidden"
    private const val LINKS = "kako_share_links"
    private const val EDITS = "kako_share_edits"
    private const val DAY_MS = 24 * 3600 * 1000L
    private const val NAME_LENGTH = 60
    private const val PICTURE_PX = 96
    private const val PICTURE_BYTES = 128 * 1024

    /**
     * A place inside the app [app]. [name] and [picture], a small PNG in Base64, are what the app gave
     * when it was chosen; what was changed since is a [KakoShareEdit].
     */
    data class Link(val app: String, val destination: String, val name: String, val picture: String? = null) {
        val key: String get() = "link:$app:$destination"
    }

    private fun texts(context: Context, key: String): List<String> = runCatching {
        JSONArray(KakoTheme.prefs(context).getString(key, "[]")).let { a -> List(a.length()) { a.getString(it) } }
    }.getOrDefault(emptyList())

    private fun SharedPreferences.Editor.put(key: String, to: List<String>) {
        if (to.isEmpty()) remove(key) else putString(key, JSONArray(to).toString())
    }

    private fun setTexts(context: Context, key: String, to: List<String>) = KakoTheme.prefs(context).edit { put(key, to) }

    fun order(context: Context): List<String> = texts(context, ORDER)

    fun setOrder(context: Context, to: List<String>) = setTexts(context, ORDER, to)

    /**
     * Keeps the order of the pills in [shown]. The dialog shows only what takes the thing being
     * shared; a pill that is not in it now stays behind the one it used to follow.
     */
    fun keepOrder(context: Context, shown: List<String>) {
        val merged = mutableListOf<String>()
        val behind = mutableMapOf<String, MutableList<String>>()
        var last: String? = null
        for (key in order(context)) {
            val after = last
            when {
                key in shown -> last = key
                after == null -> merged += key
                else -> behind.getOrPut(after) { mutableListOf() } += key
            }
        }
        shown.forEach { key ->
            merged += key
            merged += behind[key].orEmpty()
        }
        setOrder(context, merged)
    }

    fun hidden(context: Context): List<String> = texts(context, HIDDEN)

    fun setHidden(context: Context, key: String, hide: Boolean) =
        setTexts(context, HIDDEN, hidden(context) - key + if (hide) listOf(key) else emptyList())

    fun links(context: Context): List<Link> = texts(context, LINKS).mapNotNull { text ->
        runCatching { JSONObject(text).let { Link(it.getString("app"), it.getString("destination"), it.optString("name"), it.optString("picture").ifEmpty { null }) } }.getOrNull()
    }

    private fun packed(links: List<Link>) = links.map {
        JSONObject().put("app", it.app).put("destination", it.destination).put("name", it.name).putOpt("picture", it.picture).toString()
    }

    /** The edits by the key of their pill. That of an app that is gone stays: it may come back. */
    internal fun edits(context: Context): Map<String, KakoShareEdit> = runCatching {
        val all = JSONObject(KakoTheme.prefs(context).getString(EDITS, null) ?: "{}")
        all.keys().asSequence().associateWith { key ->
            all.getJSONObject(key).let {
                KakoShareEdit(
                    it.optString("name").ifEmpty { null },
                    it.optString("icon").ifEmpty { null },
                    it.optString("picture").ifEmpty { null }?.let { png -> KakoSharePicture(png, it.optBoolean("ofApp")) },
                    if (it.has("color")) it.getInt("color") else null,
                    it.optBoolean("frame"),
                    it.optBoolean("text"),
                )
            }
        }
    }.getOrDefault(emptyMap())

    private fun SharedPreferences.Editor.put(edits: Map<String, KakoShareEdit>) {
        if (edits.isEmpty()) {
            remove(EDITS)
            return
        }
        val all = JSONObject()
        edits.forEach { (key, e) ->
            val one = JSONObject().putOpt("name", e.name).putOpt("icon", e.icon).putOpt("picture", e.picture?.png).putOpt("color", e.color)
            if (e.picture?.ofApp == true) one.put("ofApp", true)
            if (e.frame) one.put("frame", true)
            if (e.text) one.put("text", true)
            all.put(key, one)
        }
        putString(EDITS, all.toString())
    }

    internal fun setEdit(context: Context, key: String, edit: KakoShareEdit?) {
        val now = edits(context) - key
        KakoTheme.prefs(context).edit { put(if (edit == null) now else now + (key to edit)) }
    }

    /**
     * Puts [link] in the place of the one with the key [old], or before all others when that is null.
     * Another destination is another key: its place in the order and its edits go along, all in one
     * write. False, with nothing written, when another pill has the destination already.
     */
    internal fun save(context: Context, old: String?, link: Link, edit: KakoShareEdit?): Boolean {
        val key = link.key
        val now = links(context)
        if (key != old && now.any { it.key == key }) return false
        val links = if (now.any { it.key == old }) now.map { if (it.key == old) link else it } else now + link
        val order = order(context).let { order ->
            when (old) {
                key -> order
                null -> listOf(key) + (order - key)
                else -> (order - key).map { if (it == old) key else it }
            }
        }
        val edits = edits(context).filterKeys { it != key && it != old }
        KakoTheme.prefs(context).edit {
            put(LINKS, packed(links))
            put(ORDER, order)
            put(if (edit == null) edits else edits + (key to edit))
        }
        return true
    }

    fun remove(context: Context, link: Link) {
        val links = links(context).filter { it.key != link.key }
        val order = order(context) - link.key
        val edits = edits(context) - link.key
        KakoTheme.prefs(context).edit {
            put(LINKS, packed(links))
            put(ORDER, order)
            put(edits)
        }
    }

    /** What the other app answered; [guarded]: it says that the contact is a protected one. */
    internal class Picked(val destination: String, val label: String?, val picture: String?, val guarded: Boolean)

    /** Asks the app (first) to let one of its destinations be chosen, the present one (second) marked; null: none was. */
    internal class Pick : ActivityResultContract<Pair<String, String?>, Picked?>() {
        override fun createIntent(context: Context, input: Pair<String, String?>): Intent =
            Intent(ACTION_PICK).setPackage(input.first).apply { input.second?.let { putExtra(EXTRA_DESTINATION, it) } }

        override fun parseResult(resultCode: Int, intent: Intent?): Picked? {
            if (resultCode != Activity.RESULT_OK || intent == null) return null
            val to = intent.getStringExtra(EXTRA_DESTINATION)
            if (to.isNullOrEmpty()) return null
            return Picked(
                to,
                intent.getStringExtra(EXTRA_LABEL)?.ifBlank { null },
                picture(intent.getByteArrayExtra(EXTRA_ICON)),
                intent.getBooleanExtra(EXTRA_PROTECTED, false),
            )
        }
    }

    // It comes from another app: its size is looked at before it is decoded, and what is kept is
    // encoded anew. One that is not as agreed is left out.
    private fun picture(bytes: ByteArray?): String? = runCatching {
        if (bytes == null || bytes.size !in 1..PICTURE_BYTES) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outMimeType != "image/png" || bounds.outWidth !in 1..PICTURE_PX || bounds.outHeight !in 1..PICTURE_PX) return null
        KakoShareIcons.packed(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
    }.getOrNull()

    /** The apps that have places of their own to offer: package and name. */
    fun offering(context: Context): Map<String, String> {
        val pm = context.packageManager
        return pm.queryIntentActivities(Intent(ACTION_PICK), PackageManager.MATCH_DEFAULT_ONLY)
            .filter { it.activityInfo.exported && it.activityInfo.packageName != context.packageName }
            .associate { it.activityInfo.packageName to it.activityInfo.applicationInfo.loadLabel(pm).toString() }
    }

    /**
     * Sends what [send] carries to the target at once. A text or an address goes as it is where the app
     * says that it takes that, else as a small file. False when it could not. Not for the main thread.
     */
    fun deliver(context: Context, link: Link, send: Intent): Boolean = runCatching {
        val stream = IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java)
        val window = if (stream == null) textWindow(context, link) else null
        if (window != null) {
            context.startActivity(
                Intent(ACTION_SEND_TO).setComponent(window).setType("text/plain")
                    .putExtra(EXTRA_DESTINATION, link.destination)
                    .putExtra(Intent.EXTRA_TEXT, send.getStringExtra(Intent.EXTRA_TEXT).orEmpty()),
            )
            return true
        }
        val file = if (stream == null) textFile(context, send.getStringExtra(Intent.EXTRA_SUBJECT), send.getStringExtra(Intent.EXTRA_TEXT).orEmpty()) else null
        val uri = stream ?: FileProvider.getUriForFile(context, "${context.packageName}.feature.downloads.fileprovider", file!!)
        val type = when {
            file != null -> if (file.extension == "html") "text/html" else "text/plain"
            // The type of a mail is that of the letter, not of the file in it.
            send.hasExtra(Intent.EXTRA_EMAIL) -> context.contentResolver.getType(uri)
            else -> send.type
        } ?: "*/*"
        val intent = sending(context, link, uri, type) ?: return false
        // The transfer may outlive the window it began in, and with it the right to read.
        runCatching { context.grantUriPermission(link.app, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        context.startActivity(intent)
    }.isSuccess

    /** The window of the target's app that takes a text as it is; null when it has none. */
    private fun textWindow(context: Context, link: Link): ComponentName? = context.packageManager
        .queryIntentActivities(
            Intent(ACTION_SEND_TO).setPackage(link.app).setType("text/plain"),
            PackageManager.MATCH_DEFAULT_ONLY or PackageManager.GET_META_DATA,
        )
        .firstOrNull { it.activityInfo.exported && it.activityInfo.metaData?.getBoolean(TAKES_TEXT) == true }
        ?.let { ComponentName(it.activityInfo.packageName, it.activityInfo.name) }

    /** First the app's own small dialog over our screen, else its ordinary share; null when the app is gone. */
    private fun sending(context: Context, link: Link, uri: Uri, type: String): Intent? =
        listOf(ACTION_SEND_TO, Intent.ACTION_SEND).firstNotNullOfOrNull { action ->
            val intent = Intent(action).setPackage(link.app).setType(type)
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY).firstOrNull { it.activityInfo.exported }?.let {
                intent.setComponent(ComponentName(it.activityInfo.packageName, it.activityInfo.name))
                    .putExtra(EXTRA_DESTINATION, link.destination)
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    // The system fills the clip data for its own send actions only, and the right to read goes by it.
                    .apply { clipData = ClipData.newRawUri("", uri) }
            }
        }

    /** An address becomes a small page that leads to it, so that a tap opens it; other text stays text. */
    private fun textFile(context: Context, title: String?, text: String): File {
        val plain = text.trim()
        val address = Regex("(?i)https?://\\S+").matches(plain)
        val head = title?.trim()?.ifEmpty { null } ?: (if (address) plain.toUri().host else null) ?: context.getString(R.string.app_name)
        val name = head.replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]+"), " ").trim().trimStart('.').let {
            if (it.codePointCount(0, it.length) > NAME_LENGTH) it.substring(0, it.offsetByCodePoints(0, NAME_LENGTH)).trim() + "…" else it
        }.ifEmpty { "share" }
        val content = if (address) {
            val url = TextUtils.htmlEncode(plain)
            val shown = TextUtils.htmlEncode(head)
            "<!DOCTYPE html>\n<html><head><meta charset=\"utf-8\"><title>$shown</title>" +
                "<meta http-equiv=\"refresh\" content=\"0;url=$url\"></head>\n<body><p>$shown</p><p><a href=\"$url\">$url</a></p></body></html>\n"
        } else {
            text
        }
        // A place in the cache for a file on its way; those of earlier days are cleared away.
        val root = File(context.cacheDir, "kako_share")
        val now = System.currentTimeMillis()
        root.listFiles()?.filter { now - it.lastModified() > DAY_MS }?.forEach { it.deleteRecursively() }
        val directory = File(root, now.toString()).apply { mkdirs() }
        return File(directory, name + if (address) ".html" else ".txt").apply { writeText(content) }
    }
}
