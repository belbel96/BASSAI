package com.example.mediaapp.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrl

/**
 * عميل لسيرفرات الوسائط الشخصية Jellyfin و Emby (واجهتاهما متقاربتان).
 * يتصل بسيرفرك أنت، ولا يتضمن أي مصدر محتوى.
 */
@Serializable
data class ServerAccount(
    val kind: String, // jellyfin | emby
    val baseUrl: String,
    val userId: String,
    val token: String,
    val name: String,
) {
    val root: String get() = baseUrl + if (kind == "emby") "/emby" else ""
    val label: String
        get() = "${if (kind == "emby") "Emby" else "Jellyfin"} · $name @ " +
            baseUrl.removePrefix("http://").removePrefix("https://")
}

@Serializable
data class SrvItem(
    val id: String,
    val name: String,
    val type: String,
    val overview: String? = null,
    val season: Int? = null,
    val index: Int? = null,
    val serverUrl: String,
)

object MediaServers {
    private const val AUTH =
        "MediaBrowser Client=\"MediaApp\", Device=\"Android\", DeviceId=\"mediaapp-android\", Version=\"1.0\""

    fun normalize(u: String): String {
        var s = u.trim().trimEnd('/')
        if (!s.startsWith("http://") && !s.startsWith("https://")) s = "http://$s"
        return s
    }

    private fun headers(a: ServerAccount) =
        mapOf("X-Emby-Authorization" to AUTH, "X-Emby-Token" to a.token)

    suspend fun login(kind: String, url: String, user: String, pw: String): ServerAccount {
        val base = normalize(url)
        val prefix = if (kind == "emby") "/emby" else ""
        val body = buildJsonObject {
            put("Username", user)
            put("Pw", pw)
        }.toString()
        val o = Http.postJson(
            "$base$prefix/Users/AuthenticateByName", body,
            mapOf("X-Emby-Authorization" to AUTH),
        ).obj() ?: error("رد غير صالح من السيرفر")
        val token = o["AccessToken"].str() ?: error("فشل الدخول")
        val u = o["User"].obj()
        val uid = u?.get("Id").str() ?: error("لا يوجد مستخدم")
        return ServerAccount(kind, base, uid, token, u?.get("Name").str() ?: user)
    }

    private fun parse(a: ServerAccount, o: JsonObject): SrvItem? = SrvItem(
        id = o["Id"].str() ?: return null,
        name = o["Name"].str() ?: "",
        type = o["Type"].str() ?: "",
        overview = o["Overview"].str(),
        season = o["ParentIndexNumber"].str()?.toIntOrNull(),
        index = o["IndexNumber"].str()?.toIntOrNull(),
        serverUrl = a.baseUrl,
    )

    suspend fun library(a: ServerAccount, query: String): List<SrvItem> {
        val b = "${a.root}/Users/${a.userId}/Items".toHttpUrl().newBuilder()
            .addQueryParameter("Recursive", "true")
            .addQueryParameter("IncludeItemTypes", "Movie,Series")
            .addQueryParameter("Fields", "Overview")
            .addQueryParameter("Limit", "80")
        if (query.isBlank()) {
            b.addQueryParameter("SortBy", "DateCreated").addQueryParameter("SortOrder", "Descending")
        } else {
            b.addQueryParameter("SearchTerm", query.trim())
        }
        return Http.getJson(b.build().toString(), headers(a)).obj()?.get("Items").arr().orEmpty()
            .mapNotNull { it.obj()?.let { o -> parse(a, o) } }
    }

    suspend fun episodes(a: ServerAccount, seriesId: String): List<SrvItem> {
        val url = "${a.root}/Shows/$seriesId/Episodes".toHttpUrl().newBuilder()
            .addQueryParameter("UserId", a.userId)
            .addQueryParameter("Fields", "Overview")
            .build().toString()
        return Http.getJson(url, headers(a)).obj()?.get("Items").arr().orEmpty()
            .mapNotNull { it.obj()?.let { o -> parse(a, o) } }
    }

    fun poster(a: ServerAccount, id: String) =
        "${a.root}/Items/$id/Images/Primary?maxHeight=450&api_key=${a.token}"

    fun backdrop(a: ServerAccount, id: String) =
        "${a.root}/Items/$id/Images/Backdrop?maxWidth=900&api_key=${a.token}"

    fun streamUrl(a: ServerAccount, id: String) =
        "${a.root}/Videos/$id/stream?static=true&MediaSourceId=$id&api_key=${a.token}"

    /** تحويل HLS من السيرفر (تجريبي) عندما لا يدعم الجهاز صيغة الملف الأصلية. */
    fun hlsUrl(a: ServerAccount, id: String) =
        "${a.root}/Videos/$id/master.m3u8?MediaSourceId=$id&VideoCodec=h264&AudioCodec=aac&api_key=${a.token}"

    suspend fun subtitles(a: ServerAccount, id: String): List<SubTrack> {
        val o = Http.getJson("${a.root}/Users/${a.userId}/Items/$id", headers(a)).obj()
        val ms = o?.get("MediaSources").arr()?.firstOrNull().obj() ?: return emptyList()
        val msId = ms["Id"].str() ?: id
        val ext = if (a.kind == "emby") "srt" else "vtt"
        val mime = if (a.kind == "emby") "application/x-subrip" else "text/vtt"
        return ms["MediaStreams"].arr().orEmpty().mapNotNull { s ->
            val so = s.obj() ?: return@mapNotNull null
            if (so["Type"].str() != "Subtitle") return@mapNotNull null
            val idx = so["Index"].str() ?: return@mapNotNull null
            val lang = so["Language"].str()
            val label = so["DisplayTitle"].str() ?: lang ?: "ترجمة $idx"
            SubTrack(
                url = "${a.root}/Videos/$id/$msId/Subtitles/$idx/Stream.$ext?api_key=${a.token}",
                language = lang,
                label = label,
                mime = mime,
            )
        }
    }
}
