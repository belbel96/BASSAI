package com.example.mediaapp.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.mediaapp.SourcesViewModel
import com.example.mediaapp.data.Fav
import com.example.mediaapp.data.StremioItem
import kotlinx.serialization.json.Json

@Composable
fun AddonsScreen(sv: SourcesViewModel, onPlay: (String) -> Unit) {
    val opened = sv.opened
    when {
        opened != null -> StremioItemScreen(sv, opened, onPlay)
        sv.catalogTitle != null -> CatalogScreen(sv)
        else -> AddonListScreen(sv)
    }
}

@Composable
private fun AddonListScreen(sv: SourcesViewModel) {
    var url by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("إضافات Stremio", style = MaterialTheme.typography.headlineSmall)
        Text(
            "ثبّت أي إضافة برابط manifest.json أو stremio://. أنت المسؤول عن الإضافات التي تثبّتها وعن حق تشغيل محتواها.",
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
            value = url, onValueChange = { url = it },
            label = { Text("رابط الإضافة") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = { sv.addAddon(url); url = "" }, modifier = Modifier.fillMaxWidth()) {
            Text("تثبيت")
        }
        sv.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        sv.addons.forEach { addon ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(addon.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { sv.removeAddon(addon) }) { Text("إزالة") }
                    }
                    if (addon.hasStreams) Text("يوفّر روابط مشاهدة", style = MaterialTheme.typography.labelSmall)
                    addon.catalogs.forEach { c ->
                        TextButton(onClick = { sv.openCatalog(addon, c) }) {
                            Text("${c.name} (${c.type})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatalogScreen(sv: SourcesViewModel) {
    Column(Modifier.fillMaxSize().padding(top = 24.dp)) {
        TextButton(onClick = sv::closeCatalog) { Text("← رجوع") }
        Text(
            sv.catalogTitle ?: "",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (sv.busy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(110.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            gridItems(sv.catalogItems) { PosterTile(it.name, it.poster) { sv.openItem(it) } }
        }
    }
}

@Composable
private fun StremioItemScreen(sv: SourcesViewModel, item: StremioItem, onPlay: (String) -> Unit) {
    val uriHandler = LocalUriHandler.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(onClick = sv::closeItem) { Text("← رجوع") }
        FavButton(
            Fav(
                "stremio", "${item.type}:${item.id}", item.name, item.poster,
                Json.encodeToString(StremioItem.serializer(), item),
            )
        )
        Row {
            AsyncImage(
                model = item.poster, contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(110.dp).height(165.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(item.name, style = MaterialTheme.typography.titleLarge)
                Text(item.description ?: "", style = MaterialTheme.typography.bodySmall, maxLines = 8)
            }
        }
        Text("روابط المشاهدة", style = MaterialTheme.typography.titleMedium)
        if (sv.busy) CircularProgressIndicator()
        if (!sv.busy && sv.streams.isEmpty()) {
            Text("لا توجد روابط. ثبّت إضافة توفّر روابط مشاهدة من تبويب الإضافات.", style = MaterialTheme.typography.bodySmall)
        }
        sv.streams.forEach { (addonName, s) ->
            when {
                s.url != null -> Button(onClick = { onPlay(s.url) }, modifier = Modifier.fillMaxWidth()) {
                    Text("▶ $addonName: ${s.title}", maxLines = 2)
                }
                s.externalUrl != null -> OutlinedButton(
                    onClick = { uriHandler.openUri(s.externalUrl) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("فتح خارجيًا: ${s.title}", maxLines = 2) }
                else -> Text(
                    "$addonName: ${s.title} (تورنت — غير مدعوم في هذا التطبيق)",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
