package com.example.mediaapp.data

import android.content.Context
import com.example.mediaapp.BuildConfig
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApi {
    @GET("trending/{type}/week")
    suspend fun trending(
        @Path("type") type: String,
        @Query("language") language: String = "ar",
    ): PageResponse

    @GET("search/multi")
    suspend fun search(
        @Query("query") query: String,
        @Query("language") language: String = "ar",
    ): PageResponse
}

object Network {
    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val url = chain.request().url.newBuilder()
                .addQueryParameter("api_key", BuildConfig.TMDB_API_KEY)
                .build()
            chain.proceed(chain.request().newBuilder().url(url).build())
        }
        .build()

    val api: TmdbApi = Retrofit.Builder()
        .baseUrl("https://api.themoviedb.org/3/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(TmdbApi::class.java)
}

/** يحفظ روابط المشاهدة (وروابط الترجمة الاختيارية) لكل عنوان محليًا على الجهاز. */
class SourceStore(context: Context) {
    private val prefs = context.getSharedPreferences("sources", Context.MODE_PRIVATE)

    private fun encode(s: VideoSource) = "${s.label}||${s.url}||${s.subtitleUrl.orEmpty()}"

    fun get(itemId: Int): List<VideoSource> =
        prefs.getStringSet("item_$itemId", emptySet()).orEmpty()
            .mapNotNull {
                val parts = it.split("||", limit = 3)
                if (parts.size >= 2) {
                    VideoSource(parts[0], parts[1], parts.getOrNull(2)?.takeIf { s -> s.isNotBlank() })
                } else null
            }

    fun add(itemId: Int, source: VideoSource) {
        val set = prefs.getStringSet("item_$itemId", emptySet()).orEmpty().toMutableSet()
        set.add(encode(source))
        prefs.edit().putStringSet("item_$itemId", set).apply()
    }

    fun remove(itemId: Int, source: VideoSource) {
        val set = prefs.getStringSet("item_$itemId", emptySet()).orEmpty().toMutableSet()
        set.remove(encode(source))
        set.remove("${source.label}||${source.url}")
        prefs.edit().putStringSet("item_$itemId", set).apply()
    }
}
