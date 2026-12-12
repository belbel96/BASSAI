package com.example.mediaapp

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.mediaapp.data.MediaServers
import com.example.mediaapp.data.PlayRequest
import com.example.mediaapp.data.ServerAccount
import com.example.mediaapp.data.SrvItem
import com.example.mediaapp.data.SubTrack
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class ServersViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("servers", Context.MODE_PRIVATE)
    private val ser = ListSerializer(ServerAccount.serializer())

    var accounts by mutableStateOf<List<ServerAccount>>(emptyList()); private set
    var current by mutableStateOf<ServerAccount?>(null); private set
    var items by mutableStateOf<List<SrvItem>>(emptyList()); private set
    var opened by mutableStateOf<SrvItem?>(null); private set
    var episodes by mutableStateOf<List<SrvItem>>(emptyList()); private set
    var busy by mutableStateOf(false); private set
    var message by mutableStateOf<String?>(null); private set

    init {
        accounts = try {
            Json.decodeFromString(ser, prefs.getString("list", "[]")!!)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun save() {
        prefs.edit().putString("list", Json.encodeToString(ser, accounts)).apply()
    }

    fun login(kind: String, url: String, user: String, pw: String) {
        if (url.isBlank() || user.isBlank()) {
            message = "أدخل عنوان السيرفر واسم المستخدم"
            return
        }
        viewModelScope.launch {
            busy = true
            message = null
            try {
                val a = MediaServers.login(kind, url, user, pw)
                accounts = accounts.filterNot {
                    it.kind == a.kind && it.baseUrl == a.baseUrl && it.userId == a.userId
                } + a
                save()
                select(a)
            } catch (e: Exception) {
                message = "فشل تسجيل الدخول: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    fun remove(a: ServerAccount) {
        accounts = accounts - a
        save()
        if (current == a) leave()
    }

    fun select(a: ServerAccount) {
        current = a
        opened = null
        loadItems("")
    }

    fun leave() {
        current = null
        items = emptyList()
        opened = null
    }

    fun loadItems(query: String) {
        val a = current ?: return
        viewModelScope.launch {
            busy = true
            message = null
            try { items = MediaServers.library(a, query) }
            catch (e: Exception) { message = "تعذّر تحميل المكتبة: ${e.message}" }
            finally { busy = false }
        }
    }

    fun open(item: SrvItem) {
        opened = item
        episodes = emptyList()
        val a = current ?: return
        if (item.type == "Series") {
            viewModelScope.launch {
                busy = true
                try { episodes = MediaServers.episodes(a, item.id) }
                catch (e: Exception) { message = "تعذّر تحميل الحلقات: ${e.message}" }
                finally { busy = false }
            }
        }
    }

    fun close() { opened = null }

    fun openFromFav(item: SrvItem) {
        val a = accounts.firstOrNull { it.baseUrl == item.serverUrl }
        if (a == null) {
            message = "سجّل الدخول إلى هذا السيرفر أولًا"
            return
        }
        if (current != a) {
            current = a
            loadItems("")
        }
        open(item)
    }

    fun play(item: SrvItem, hls: Boolean, onReady: (PlayRequest) -> Unit) {
        val a = current ?: return
        viewModelScope.launch {
            val subs: List<SubTrack> = try { MediaServers.subtitles(a, item.id) } catch (e: Exception) { emptyList() }
            val url = if (hls) MediaServers.hlsUrl(a, item.id) else MediaServers.streamUrl(a, item.id)
            onReady(PlayRequest(url, subs, key = "srv:${a.baseUrl}:${item.id}", title = item.name))
        }
    }
}
