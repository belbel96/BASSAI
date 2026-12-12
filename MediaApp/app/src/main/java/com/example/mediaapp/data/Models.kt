package com.example.mediaapp.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MediaItem(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    val overview: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("media_type") val mediaType: String? = null,
) {
    val displayTitle: String get() = title ?: name ?: ""
    val posterUrl: String? get() = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" }
    val backdropUrl: String? get() = backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" }
}

@Serializable
data class PageResponse(val results: List<MediaItem> = emptyList())

/** مصدر مشاهدة يضيفه المستخدم (رابط فيديو مباشر يملك حق تشغيله) مع رابط ترجمة اختياري. */
data class VideoSource(val label: String, val url: String, val subtitleUrl: String? = null)

/** ملف ترجمة خارجي (srt / vtt). */
data class SubTrack(val url: String, val language: String?, val label: String, val mime: String)

/** طلب تشغيل: الرابط + الترجمات + مفتاح لحفظ موضع المشاهدة. */
data class PlayRequest(
    val url: String,
    val subtitles: List<SubTrack> = emptyList(),
    val key: String = url,
    val title: String = "",
)
