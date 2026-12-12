package com.example.mediaapp.data

import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrl

@Serializable
data class Manga(val id: String, val title: String, val cover: String?, val description: String?)
data class Chapter(val id: String, val label: String)

/** قارئ مانغا عبر واجهة MangaDex العامة (لا تحتاج مفتاحًا). */
object MangaDex {
    private const val BASE = "https://api.mangadex.org"

    private fun parseManga(o: kotlinx.serialization.json.JsonObject): Manga? {
        val id = o["id"].str() ?: return null
        val attrs = o["attributes"].obj()
        val titles = attrs?.get("title").obj()
        val title = titles?.get("en").str()
            ?: titles?.values?.firstNotNullOfOrNull { it.str() }
            ?: "بدون عنوان"
        val desc = attrs?.get("description").obj()?.get("en").str()
        val file = o["relationships"].arr().orEmpty().firstNotNullOfOrNull { r ->
            r.obj()?.takeIf { it["type"].str() == "cover_art" }
                ?.get("attributes").obj()?.get("fileName").str()
        }
        val cover = file?.let { "https://uploads.mangadex.org/covers/$id/${it}.256.jpg" }
        return Manga(id, title, cover, desc)
    }

    suspend fun list(query: String): List<Manga> {
        val b = "$BASE/manga".toHttpUrl().newBuilder()
            .addQueryParameter("limit", "24")
            .addQueryParameter("includes[]", "cover_art")
            .addQueryParameter("contentRating[]", "safe")
            .addQueryParameter("contentRating[]", "suggestive")
        if (query.isBlank()) b.addQueryParameter("order[followedCount]", "desc")
        else b.addQueryParameter("title", query.trim())
        return Http.getJson(b.build().toString()).obj()?.get("data").arr().orEmpty()
            .mapNotNull { it.obj()?.let(::parseManga) }
    }

    suspend fun chapters(mangaId: String, lang: String): List<Chapter> {
        val url = "$BASE/manga/$mangaId/feed".toHttpUrl().newBuilder()
            .addQueryParameter("translatedLanguage[]", lang)
            .addQueryParameter("order[chapter]", "asc")
            .addQueryParameter("limit", "200")
            .addQueryParameter("contentRating[]", "safe")
            .addQueryParameter("contentRating[]", "suggestive")
            .build().toString()
        return Http.getJson(url).obj()?.get("data").arr().orEmpty().mapNotNull { c ->
            val o = c.obj() ?: return@mapNotNull null
            val a = o["attributes"].obj() ?: return@mapNotNull null
            val pages = a["pages"].str()?.toIntOrNull() ?: 0
            if (pages <= 0 || a["externalUrl"].str() != null) return@mapNotNull null
            val num = a["chapter"].str() ?: "؟"
            val t = a["title"].str()?.takeIf { it.isNotBlank() }
            Chapter(o["id"].str() ?: return@mapNotNull null, if (t != null) "فصل $num — $t" else "فصل $num")
        }
    }

    suspend fun pages(chapterId: String): List<String> {
        val o = Http.getJson("$BASE/at-home/server/$chapterId").obj() ?: return emptyList()
        val base = o["baseUrl"].str() ?: return emptyList()
        val ch = o["chapter"].obj() ?: return emptyList()
        val hash = ch["hash"].str() ?: return emptyList()
        return ch["data"].arr().orEmpty().mapNotNull { it.str() }.map { "$base/data/$hash/$it" }
    }
}
