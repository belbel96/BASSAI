package com.example.mediaapp

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediaapp.data.Addon
import com.example.mediaapp.data.AddonCatalog
import com.example.mediaapp.data.Chapter
import com.example.mediaapp.data.Manga
import com.example.mediaapp.data.MangaDex
import com.example.mediaapp.data.Stremio
import com.example.mediaapp.data.StremioItem
import com.example.mediaapp.data.StremioStream
import kotlinx.coroutines.launch

class SourcesViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("addons", android.content.Context.MODE_PRIVATE)

    // ---------- إضافات Stremio ----------
    var addons by mutableStateOf<List<Addon>>(emptyList()); private set
    var message by mutableStateOf<String?>(null); private set
    var busy by mutableStateOf(false); private set
    var catalogTitle by mutableStateOf<String?>(null); private set
    var catalogItems by mutableStateOf<List<StremioItem>>(emptyList()); private set
    var opened by mutableStateOf<StremioItem?>(null); private set
    var streams by mutableStateOf<List<Pair<String, StremioStream>>>(emptyList()); private set

    // ---------- المانغا ----------
    var mangaList by mutableStateOf<List<Manga>>(emptyList()); private set
    var openedManga by mutableStateOf<Manga?>(null); private set
    var chapters by mutableStateOf<List<Chapter>>(emptyList()); private set
    var pages by mutableStateOf<List<String>?>(null); private set
    var mangaLang by mutableStateOf("en"); private set
    var mangaBusy by mutableStateOf(false); private set
    var mangaMessage by mutableStateOf<String?>(null); private set
    var lastChapterId by mutableStateOf<String?>(null); private set

    init {
        val urls = prefs.getStringSet("urls", null) ?: setOf(Stremio.DEFAULT_ADDON)
        viewModelScope.launch {
            val list = mutableListOf<Addon>()
            for (u in urls) {
                try { list += Stremio.loadAddon(u) } catch (e: Exception) { message = "تعذّر تحميل $u" }
            }
            addons = list
        }
        searchManga("")
    }

    private fun save() {
        prefs.edit().putStringSet("urls", addons.map { it.baseUrl }.toSet()).apply()
    }

    fun addAddon(input: String) {
        if (input.isBlank()) return
        viewModelScope.launch {
            try {
                val a = Stremio.loadAddon(input)
                if (addons.none { it.baseUrl == a.baseUrl }) {
                    addons = addons + a
                    save()
                }
                message = null
            } catch (e: Exception) {
                message = "رابط الإضافة غير صالح: ${e.message}"
            }
        }
    }

    fun removeAddon(a: Addon) {
        addons = addons - a
        save()
    }

    fun openCatalog(a: Addon, c: AddonCatalog) {
        viewModelScope.launch {
            busy = true
            catalogTitle = "${a.name} · ${c.name}"
            catalogItems = emptyList()
            try { catalogItems = Stremio.catalog(a, c) }
            catch (e: Exception) { message = "تعذّر تحميل الكتالوج: ${e.message}" }
            finally { busy = false }
        }
    }

    fun closeCatalog() { catalogTitle = null; catalogItems = emptyList() }

    fun openItem(item: StremioItem) {
        opened = item
        streams = emptyList()
        viewModelScope.launch {
            busy = true
            val result = mutableListOf<Pair<String, StremioStream>>()
            for (a in addons.filter { it.hasStreams }) {
                try {
                    Stremio.streams(a, item.type, item.id).forEach { result += a.name to it }
                } catch (_: Exception) { }
            }
            streams = result
            busy = false
        }
    }

    fun closeItem() { opened = null }

    // ---------- المانغا ----------
    fun searchManga(query: String) {
        viewModelScope.launch {
            mangaBusy = true
            mangaMessage = null
            try { mangaList = MangaDex.list(query) }
            catch (e: Exception) { mangaMessage = "تعذّر التحميل: ${e.message}" }
            finally { mangaBusy = false }
        }
    }

    private fun loadChapters() {
        val m = openedManga ?: return
        viewModelScope.launch {
            mangaBusy = true
            chapters = emptyList()
            try { chapters = MangaDex.chapters(m.id, mangaLang) }
            catch (e: Exception) { mangaMessage = "تعذّر تحميل الفصول: ${e.message}" }
            finally { mangaBusy = false }
        }
    }

    fun openManga(m: Manga) {
        openedManga = m
        lastChapterId = prefs.getString("last_${m.id}", null)
        loadChapters()
    }
    fun closeManga() { openedManga = null; chapters = emptyList() }
    fun setLang(lang: String) { mangaLang = lang; loadChapters() }

    fun openChapter(c: Chapter) {
        openedManga?.let { prefs.edit().putString("last_${it.id}", c.id).apply() }
        lastChapterId = c.id
        viewModelScope.launch {
            mangaBusy = true
            try { pages = MangaDex.pages(c.id) }
            catch (e: Exception) { mangaMessage = "تعذّر فتح الفصل: ${e.message}" }
            finally { mangaBusy = false }
        }
    }

    fun closeReader() { pages = null }

    fun nextChapter() {
        val i = chapters.indexOfFirst { it.id == lastChapterId }
        chapters.getOrNull(i + 1)?.let { openChapter(it) } ?: closeReader()
    }
}
