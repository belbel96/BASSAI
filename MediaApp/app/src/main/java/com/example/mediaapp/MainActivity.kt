package com.example.mediaapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.mediaapp.data.AppSettings
import com.example.mediaapp.data.Fav
import com.example.mediaapp.data.Favorites
import com.example.mediaapp.data.MediaItem
import com.example.mediaapp.data.Manga
import com.example.mediaapp.data.PlayRequest
import com.example.mediaapp.data.SrvItem
import com.example.mediaapp.data.StremioItem
import com.example.mediaapp.ui.AddonsScreen
import com.example.mediaapp.ui.AppTheme
import com.example.mediaapp.ui.DetailsScreen
import com.example.mediaapp.ui.FavoritesScreen
import com.example.mediaapp.ui.HomeScreen
import com.example.mediaapp.ui.MangaScreen
import com.example.mediaapp.ui.PlayerScreen
import com.example.mediaapp.ui.ServersScreen
import com.example.mediaapp.ui.SettingsScreen
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {
    private val vm: MediaViewModel by viewModels()
    private val sv: SourcesViewModel by viewModels()
    private val srv: ServersViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppSettings.init(this)
        Favorites.init(this)
        setContent {
            AppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    App(vm, sv, srv)
                }
            }
        }
    }
}

private const val TAB_HOME = 0
private const val TAB_ADDONS = 1
private const val TAB_SERVERS = 2
private const val TAB_MANGA = 3
private const val TAB_FAV = 4

@Composable
private fun App(vm: MediaViewModel, sv: SourcesViewModel, srv: ServersViewModel) {
    var tab by rememberSaveable { mutableIntStateOf(TAB_HOME) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    val playing = vm.playing
    val selected = vm.selected

    val canGoBack = playing != null || showSettings ||
        (tab == TAB_HOME && selected != null) ||
        (tab == TAB_ADDONS && (sv.opened != null || sv.catalogTitle != null)) ||
        (tab == TAB_SERVERS && srv.current != null) ||
        (tab == TAB_MANGA && (sv.pages != null || sv.openedManga != null))

    BackHandler(enabled = canGoBack) {
        when {
            playing != null -> vm.stopPlaying()
            showSettings -> showSettings = false
            tab == TAB_HOME -> vm.closeDetails()
            tab == TAB_ADDONS && sv.opened != null -> sv.closeItem()
            tab == TAB_ADDONS -> sv.closeCatalog()
            tab == TAB_SERVERS && srv.opened != null -> srv.close()
            tab == TAB_SERVERS -> srv.leave()
            tab == TAB_MANGA && sv.pages != null -> sv.closeReader()
            tab == TAB_MANGA -> sv.closeManga()
        }
    }

    fun openFav(f: Fav) {
        try {
            when (f.kind) {
                "tmdb" -> { tab = TAB_HOME; vm.open(Json.decodeFromString(MediaItem.serializer(), f.payload)) }
                "stremio" -> { tab = TAB_ADDONS; sv.openItem(Json.decodeFromString(StremioItem.serializer(), f.payload)) }
                "manga" -> { tab = TAB_MANGA; sv.openManga(Json.decodeFromString(Manga.serializer(), f.payload)) }
                "server" -> { tab = TAB_SERVERS; srv.openFromFav(Json.decodeFromString(SrvItem.serializer(), f.payload)) }
            }
        } catch (_: Exception) { }
    }

    if (playing != null) {
        PlayerScreen(req = playing, onClose = vm::stopPlaying)
        return
    }
    if (showSettings) {
        SettingsScreen(onClose = { showSettings = false })
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (!(tab == TAB_MANGA && sv.pages != null)) {
                NavigationBar {
                    NavigationBarItem(selected = tab == TAB_HOME, onClick = { tab = TAB_HOME },
                        icon = { Text("🎬") }, label = { Text("الرئيسية") })
                    NavigationBarItem(selected = tab == TAB_ADDONS, onClick = { tab = TAB_ADDONS },
                        icon = { Text("🧩") }, label = { Text("الإضافات") })
                    NavigationBarItem(selected = tab == TAB_SERVERS, onClick = { tab = TAB_SERVERS },
                        icon = { Text("🖥") }, label = { Text("السيرفرات") })
                    NavigationBarItem(selected = tab == TAB_MANGA, onClick = { tab = TAB_MANGA },
                        icon = { Text("📖") }, label = { Text("مانغا") })
                    NavigationBarItem(selected = tab == TAB_FAV, onClick = { tab = TAB_FAV },
                        icon = { Text("♥") }, label = { Text("المفضلة") })
                }
            }
        },
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                TAB_HOME ->
                    if (selected != null) DetailsScreen(vm, selected)
                    else HomeScreen(vm, onSettings = { showSettings = true })
                TAB_ADDONS -> AddonsScreen(sv, onPlay = { vm.play(PlayRequest(it, key = "stremio:$it")) })
                TAB_SERVERS -> ServersScreen(srv, onPlay = vm::play)
                TAB_MANGA -> MangaScreen(sv)
                else -> FavoritesScreen(onOpen = ::openFav)
            }
        }
    }
}
