package com.example.mediaapp.data

import kotlinx.serialization.Serializable

/**
 * عميل لبروتوكول إضافات Stremio المفتوح (manifest / catalog / stream).
 * التطبيق لا يتضمن أي إضافة جاهزة سوى Cinemeta (بيانات وصفية فقط)؛
 * الإضافات الأخرى يثبّتها المستخدم برابطها وعلى مسؤوليته.
 */
data class AddonCatalog(val type: String, val id: String, val name: String)

data class Addon(
    val baseUrl: String,
    val name: String,
    val catalogs: List<AddonCatalog>,
    val hasStreams: Boolean,
)

@Serializable
data class StremioItem(
    val id: String,
    val type: String,
    val name: String,
    val poster: String?,
    val description: String?,
)

data class StremioStream(
    val title: String,
    val url: String?,
    val externalUrl: String?,
    val infoHash: String?,
)

object Stremio {
    const val DEFAULT_ADDON = "https://v3-cinemeta.strem.io"

    fun normalize(input: String): String =
        input.trim()
            .replace("stremio://", "https://")
            .removeSuffix("/manifest.json")
            .trimEnd('/')

    suspend fun loadAddon(input: String): Addon {
        val base = normalize(input)
        val obj = Http.getJson("$base/manifest.json").obj() ?: error("manifest غير صالح")
        val catalogs = obj["catalogs"].arr().orEmpty().mapNotNull { c ->
            val o = c.obj() ?: return@mapNotNull null
            val type = o["type"].str() ?: return@mapNotNull null
            val id = o["id"].str() ?: return@mapNotNull null
            val needsExtra = o["extra"].arr().orEmpty().any {
                it.obj()?.get("isRequired").str() == "true"
            }
            if (needsExtra) null else AddonCatalog(type, id, o["name"].str() ?: id)
        }
        val hasStreams = obj["resources"].arr().orEmpty().any {
            (it.str() ?: it.obj()?.get("name").str()) == "stream"
        }
        return Addon(base, obj["name"].str() ?: base, catalogs, hasStreams)
    }

    suspend fun catalog(addon: Addon, c: AddonCatalog): List<StremioItem> =
        Http.getJson("${addon.baseUrl}/catalog/${c.type}/${c.id}.json")
            .obj()?.get("metas").arr().orEmpty().mapNotNull { m ->
                val o = m.obj() ?: return@mapNotNull null
                StremioItem(
                    id = o["id"].str() ?: return@mapNotNull null,
                    type = o["type"].str() ?: c.type,
                    name = o["name"].str() ?: "",
                    poster = o["poster"].str(),
                    description = o["description"].str(),
                )
            }

    suspend fun streams(addon: Addon, type: String, id: String): List<StremioStream> =
        Http.getJson("${addon.baseUrl}/stream/$type/$id.json")
            .obj()?.get("streams").arr().orEmpty().mapNotNull { s ->
                val o = s.obj() ?: return@mapNotNull null
                StremioStream(
                    title = (o["title"].str() ?: o["name"].str() ?: "رابط").replace("\n", " · "),
                    url = o["url"].str(),
                    externalUrl = o["externalUrl"].str(),
                    infoHash = o["infoHash"].str(),
                )
            }
}
