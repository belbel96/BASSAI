package com.example.mediaapp

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediaapp.data.AppSettings
import com.example.mediaapp.data.MediaItem
import com.example.mediaapp.data.Network
import com.example.mediaapp.data.PlayRequest
import com.example.mediaapp.data.SourceStore
import com.example.mediaapp.data.SubTrack
import com.example.mediaapp.data.VideoSource
import kotlinx.coroutines.launch

class MediaViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SourceStore(app)

    var movies by mutableStateOf<List<MediaItem>>(emptyList()); private set
    var series by mutableStateOf<List<MediaItem>>(emptyList()); private set
    var searchResults by mutableStateOf<List<MediaItem>?>(null); private set
    var loading by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set

    var selected by mutableStateOf<MediaItem?>(null); private set
    var sources by mutableStateOf<List<VideoSource>>(emptyList()); private set
    var playing by mutableStateOf<PlayRequest?>(null); private set

    init {
        if (BuildConfig.TMDB_API_KEY.isBlank()) {
            error = "أضف TMDB_API_KEY في ملف local.properties"
        } else {
            loadHome()
        }
    }

    fun loadHome() = viewModelScope.launch {
        loading = true
        error = null
        try {
            movies = Network.api.trending("movie").results
            series = Network.api.trending("tv").results
        } catch (e: Exception) {
            error = "تعذّر التحميل: ${e.message}"
        } finally {
            loading = false
        }
    }

    fun search(query: String) = viewModelScope.launch {
        if (query.isBlank()) {
            searchResults = null
            return@launch
        }
        try {
            searchResults = Network.api.search(query).results
                .filter { it.mediaType == "movie" || it.mediaType == "tv" }
        } catch (e: Exception) {
            error = "تعذّر البحث: ${e.message}"
        }
    }

    fun open(item: MediaItem) {
        selected = item
        sources = store.get(item.id)
    }

    fun closeDetails() { selected = null }

    fun addSource(label: String, url: String, subtitleUrl: String) {
        val item = selected ?: return
        if (url.isBlank()) return
        store.add(
            item.id,
            VideoSource(label.ifBlank { "مصدر" }, url.trim(), subtitleUrl.trim().ifBlank { null }),
        )
        sources = store.get(item.id)
    }

    fun removeSource(source: VideoSource) {
        val item = selected ?: return
        store.remove(item.id, source)
        sources = store.get(item.id)
    }

    fun playSource(s: VideoSource) {
        val subs = s.subtitleUrl?.let { u ->
            val mime = if (u.substringBefore('?').endsWith(".vtt", ignoreCase = true)) "text/vtt"
            else "application/x-subrip"
            listOf(SubTrack(u, AppSettings.subLang, "ترجمة", mime))
        }.orEmpty()
        playing = PlayRequest(s.url, subs, key = "src:${s.url}", title = selected?.displayTitle.orEmpty())
    }

    fun play(req: PlayRequest) { playing = req }
    fun stopPlaying() { playing = null }
}
