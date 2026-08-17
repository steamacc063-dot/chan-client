package social.frontpage.app

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import java.io.IOException
import java.util.UUID

// ── Sites ────────────────────────────────────────────────────────────────────

@Serializable
enum class MediaStyle { subdir, cdn }

/** An imageboard speaking the 4chan JSON read API. */
@Serializable
data class Site(
    val id: String,
    val name: String,
    val apiBase: String,
    val webBase: String,
    val mediaBase: String,
    val mediaStyle: MediaStyle,
    val canPost: Boolean,
) {
    fun imageUrl(board: String, tim: Long, ext: String): String = when (mediaStyle) {
        MediaStyle.subdir -> "$webBase/static/$board/src/$tim$ext"
        MediaStyle.cdn -> "$mediaBase/$board/$tim$ext"
    }

    fun thumbUrl(board: String, tim: Long): String = when (mediaStyle) {
        MediaStyle.subdir -> "$webBase/static/$board/thumb/${tim}s.jpg"
        MediaStyle.cdn -> "$mediaBase/$board/${tim}s.jpg"
    }

    /** Site logo/favicon. Built-ins have known-good sources; others use s2. */
    val iconUrl: String
        get() = when (id) {
            "86chan" -> "$webBase/image/favicon.png"
            "4chan" -> "https://www.google.com/s2/favicons?domain=4chan.org&sz=128"
            else -> {
                val host = webBase.removePrefix("https://").removePrefix("http://").substringBefore("/")
                if (host.isEmpty()) "" else "https://www.google.com/s2/favicons?domain=$host&sz=128"
            }
        }

    /** Only 86chan-style self-hosts serve the cross-board homepage feeds. */
    val hasHomeFeed: Boolean get() = id == "86chan"

    companion object {
        val Chan86 = Site(
            "86chan", "86chan",
            "https://86chan.fly.dev", "https://86chan.fly.dev",
            "", MediaStyle.subdir, canPost = true,
        )
        val FourChan = Site(
            "4chan", "4chan",
            "https://a.4cdn.org", "https://boards.4chan.org",
            "https://i.4cdn.org", MediaStyle.cdn, canPost = false,
        )
    }
}

object SiteStore {
    private lateinit var prefs: SharedPreferences
    private val json = Json { ignoreUnknownKeys = true }

    var custom by mutableStateOf(listOf<Site>())
        private set
    var currentId by mutableStateOf("86chan")
        private set

    val sites: List<Site> get() = listOf(Site.Chan86, Site.FourChan) + custom
    val current: Site get() = sites.firstOrNull { it.id == currentId } ?: Site.Chan86
    fun site(id: String): Site? = sites.firstOrNull { it.id == id }

    fun init(context: Context) {
        prefs = context.getSharedPreferences("sites", Context.MODE_PRIVATE)
        currentId = prefs.getString("currentSite", "86chan") ?: "86chan"
        prefs.getString("customSites", null)?.let {
            custom = runCatching { json.decodeFromString<List<Site>>(it) }.getOrDefault(emptyList())
        }
    }

    fun select(id: String) {
        currentId = id
        prefs.edit().putString("currentSite", id).apply()
    }

    fun addCustom(name: String, base: String, style: MediaStyle, canPost: Boolean) {
        val trimmed = base.trimEnd('/')
        custom = custom + Site(
            "custom-${UUID.randomUUID().toString().take(8)}", name,
            trimmed, trimmed, trimmed, style, canPost,
        )
        persist()
    }

    fun removeCustom(site: Site) {
        custom = custom.filter { it.id != site.id }
        if (currentId == site.id) select("86chan")
        persist()
    }

    private fun persist() {
        prefs.edit().putString("customSites", json.encodeToString(custom)).apply()
    }
}

// ── Models (4chan JSON schema) ───────────────────────────────────────────────

@Serializable
data class ChanBoard(val board: String = "", val title: String = "")

@Serializable
data class BoardsResponse(val boards: List<ChanBoard> = emptyList())

@Serializable
data class ChanPost(
    val no: Long = 0,
    val resto: Long = 0,
    val time: Long = 0,
    val name: String = "Anonymous",
    val trip: String? = null,
    val sub: String? = null,
    val com: String? = null,
    val tim: Long? = null,
    val ext: String? = null,
    val filename: String? = null,
    val replies: Int = 0,
    val images: Int = 0,
    val sticky: Int = 0,
    val closed: Int = 0,
) {
    val subject: String get() = ChanHtml.plain(sub ?: "")
    val hasImage: Boolean get() = tim != null && ext != null

    val timeAgo: String
        get() {
            if (time == 0L) return ""
            val seconds = (System.currentTimeMillis() / 1000 - time).coerceAtLeast(0)
            return when {
                seconds < 60 -> "now"
                seconds < 3_600 -> "${seconds / 60}m"
                seconds < 86_400 -> "${seconds / 3_600}h"
                seconds < 86_400L * 30 -> "${seconds / 86_400}d"
                else -> "${seconds / (86_400L * 30)}mo"
            }
        }
}

@Serializable
data class CatalogPage(val page: Int = 0, val threads: List<ChanPost> = emptyList())

@Serializable
data class ChanThread(val posts: List<ChanPost> = emptyList())

@Serializable
data class RecentPost(
    val board: String = "",
    val bname: String = "",
    val no: Long = 0,
    val resto: Long = 0,
    val thread: Long = 0,
    val sub: String? = null,
    val com: String? = null,
    val name: String? = null,
    val tim: Long? = null,
    val ext: String? = null,
    val time: Long = 0,
) {
    val subject: String get() = ChanHtml.plain(sub ?: "")
    val timeAgo: String
        get() {
            if (time == 0L) return ""
            val seconds = (System.currentTimeMillis() / 1000 - time).coerceAtLeast(0)
            return when {
                seconds < 60 -> "now"
                seconds < 3_600 -> "${seconds / 60}m"
                seconds < 86_400 -> "${seconds / 3_600}h"
                seconds < 86_400L * 30 -> "${seconds / 86_400}d"
                else -> "${seconds / (86_400L * 30)}mo"
            }
        }
}

@Serializable
data class RecentResponse(val posts: List<RecentPost> = emptyList())

// ── API ──────────────────────────────────────────────────────────────────────

class ChanException(message: String) : Exception(message)

object ChanApi {
    private val client = OkHttpClient()
    private val noRedirectClient = OkHttpClient.Builder().followRedirects(false).build()
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    private suspend fun fetch(url: String): String = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).header("Cache-Control", "no-cache").build()
        val response = try {
            client.newCall(request).execute()
        } catch (_: IOException) {
            throw ChanException("Network error — check your connection.")
        }
        response.use {
            if (it.code == 404) throw ChanException("Not found (404) — board may be empty or the site has no JSON API.")
            it.body?.string() ?: ""
        }
    }

    suspend fun boards(site: Site): List<ChanBoard> =
        runCatching { json.decodeFromString<BoardsResponse>(fetch("${site.apiBase}/boards.json")).boards }
            .getOrElse { if (it is ChanException) throw it else throw ChanException("Unexpected response — not a 4chan-compatible API?") }

    suspend fun catalog(site: Site, board: String): List<ChanPost> =
        runCatching { json.decodeFromString<List<CatalogPage>>(fetch("${site.apiBase}/$board/catalog.json")).flatMap { it.threads } }
            .getOrElse { if (it is ChanException) throw it else throw ChanException("Unexpected response — not a 4chan-compatible API?") }

    suspend fun thread(site: Site, board: String, no: Long): List<ChanPost> =
        runCatching { json.decodeFromString<ChanThread>(fetch("${site.apiBase}/$board/thread/$no.json")).posts }
            .getOrElse { if (it is ChanException) throw it else throw ChanException("Unexpected response — not a 4chan-compatible API?") }

    suspend fun recent(site: Site, repliesOnly: Boolean): List<RecentPost> {
        val path = if (repliesOnly) "replies.json" else "recent.json"
        return runCatching { json.decodeFromString<RecentResponse>(fetch("${site.apiBase}/$path")).posts }
            .getOrElse { if (it is ChanException) throw it else throw ChanException("Unexpected response — no recent feed?") }
    }

    /** Yotsuba form post; success = 301 redirect to the thread. */
    suspend fun post(
        site: Site, board: String, resto: Long?,
        name: String, subject: String, comment: String,
        imageBytes: ByteArray?, imageName: String,
    ): Unit = withContext(Dispatchers.IO) {
        val builder = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("MAX_FILE_SIZE", "4194304")
            .addFormDataPart("mode", "regist")
            .addFormDataPart("name", name)
            .addFormDataPart("email", "")
            .addFormDataPart("sub", subject)
            .addFormDataPart("com", comment)
            .addFormDataPart("pwd", postPassword())
        if (resto != null) builder.addFormDataPart("resto", resto.toString())
        builder.addFormDataPart(
            "upfile", if (imageBytes == null) "" else imageName,
            (imageBytes ?: ByteArray(0)).toRequestBody("application/octet-stream".toMediaType()),
        )

        val request = Request.Builder()
            .url("${site.webBase}/imgboard.php?board=$board")
            .post(builder.build())
            .build()
        val response = try {
            noRedirectClient.newCall(request).execute()
        } catch (_: IOException) {
            throw ChanException("Network error — check your connection.")
        }
        response.use {
            if (it.code == 301 || it.code == 302) return@withContext
            val html = it.body?.string() ?: ""
            throw ChanException(extractError(html))
        }
    }

    private fun postPassword(): String {
        val prefs = appPrefs ?: return "chanclient"
        prefs.getString("postPwd", null)?.let { return it }
        val generated = UUID.randomUUID().toString().take(8)
        prefs.edit().putString("postPwd", generated).apply()
        return generated
    }

    var appPrefs: SharedPreferences? = null

    private fun extractError(html: String): String {
        // yotsuba puts the reason in <span id="errmsg">; fall back to headings.
        Regex("<span[^>]*id=\"errmsg\"[^>]*>(.*?)</span>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .find(html)?.let {
                val inner = ChanHtml.plain(it.groupValues[1]).trim()
                if (inner.isNotEmpty()) return inner
            }
        for (tag in listOf("h1", "h2", "b")) {
            Regex("<$tag[^>]*>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL).find(html)?.let { match ->
                val inner = ChanHtml.plain(match.groupValues[1]).trim()
                if (inner.isNotEmpty()) return inner
            }
        }
        return "The post was rejected."
    }
}

// ── Watched threads (local) ──────────────────────────────────────────────────

@Serializable
data class WatchedThread(
    val siteId: String,
    val board: String,
    val no: Long,
    val title: String,
    val thumb: String,
    val knownReplies: Int,
    val newReplies: Int = 0,
) {
    val key: String get() = "$siteId/$board/$no"
}

object WatchedStore {
    private lateinit var prefs: SharedPreferences
    private val json = Json { ignoreUnknownKeys = true }

    var items by mutableStateOf(listOf<WatchedThread>())
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("watched", Context.MODE_PRIVATE)
        prefs.getString("items", null)?.let {
            items = runCatching { json.decodeFromString<List<WatchedThread>>(it) }.getOrDefault(emptyList())
        }
    }

    fun isWatching(siteId: String, board: String, no: Long): Boolean =
        items.any { it.siteId == siteId && it.board == board && it.no == no }

    fun toggle(siteId: String, board: String, no: Long, title: String, thumb: String, replies: Int) {
        items = if (isWatching(siteId, board, no)) {
            items.filter { !(it.siteId == siteId && it.board == board && it.no == no) }
        } else {
            items + WatchedThread(siteId, board, no, title, thumb, replies)
        }
        persist()
    }

    fun markRead(siteId: String, board: String, no: Long, replies: Int) {
        items = items.map {
            if (it.siteId == siteId && it.board == board && it.no == no) {
                it.copy(knownReplies = maxOf(it.knownReplies, replies), newReplies = 0)
            } else it
        }
        persist()
    }

    suspend fun refreshCounts() {
        items = items.map { item ->
            val site = SiteStore.site(item.siteId) ?: return@map item
            runCatching { ChanApi.thread(site, item.board, item.no) }
                .map { posts -> item.copy(newReplies = ((posts.size - 1) - item.knownReplies).coerceAtLeast(0)) }
                .getOrElse { item.copy(newReplies = -1) }
        }
        persist()
    }

    private fun persist() {
        prefs.edit().putString("items", json.encodeToString(items)).apply()
    }
}
