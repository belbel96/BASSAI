package com.example.mediaapp.ui

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.mediaapp.SourcesViewModel
import com.example.mediaapp.data.Fav
import com.example.mediaapp.data.Manga
import kotlinx.serialization.json.Json

@Composable
fun MangaScreen(sv: SourcesViewModel) {
    val pages = sv.pages
    val manga = sv.openedManga
    when {
        pages != null -> Reader(sv, pages)
        manga != null -> MangaDetails(sv, manga)
        else -> MangaList(sv)
    }
}

@Composable
private fun MangaList(sv: SourcesViewModel) {
    var query by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(top = 36.dp)) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("ابحث عن مانغا…") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { sv.searchManga(query) }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        if (sv.mangaBusy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(8.dp))
        sv.mangaMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(110.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            gridItems(sv.mangaList) { PosterTile(it.title, it.cover) { sv.openManga(it) } }
        }
    }
}

@Composable
private fun MangaDetails(sv: SourcesViewModel, m: Manga) {
    val last = sv.chapters.firstOrNull { it.id == sv.lastChapterId }
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            TextButton(onClick = sv::closeManga) { Text("← رجوع") }
            Row {
                AsyncImage(
                    model = m.cover, contentDescription = m.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.width(110.dp).height(165.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(m.title, style = MaterialTheme.typography.titleLarge)
                    Text(m.description ?: "", style = MaterialTheme.typography.bodySmall, maxLines = 6)
                }
            }
            FavButton(
                Fav("manga", m.id, m.title, m.cover, Json.encodeToString(Manga.serializer(), m))
            )
            if (last != null) {
                Button(onClick = { sv.openChapter(last) }, modifier = Modifier.fillMaxWidth()) {
                    Text("متابعة القراءة: ${last.label}", maxLines = 1)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                OutlinedButton(onClick = { sv.setLang("en") }) {
                    Text(if (sv.mangaLang == "en") "✓ English" else "English")
                }
                OutlinedButton(onClick = { sv.setLang("ar") }) {
                    Text(if (sv.mangaLang == "ar") "✓ العربية" else "العربية")
                }
            }
            if (sv.mangaBusy) CircularProgressIndicator()
            sv.mangaMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (!sv.mangaBusy && sv.chapters.isEmpty()) {
                Text("لا توجد فصول بهذه اللغة.", style = MaterialTheme.typography.bodySmall)
            }
        }
        items(sv.chapters) { c ->
            val mark = if (c.id == sv.lastChapterId) "◀ " else ""
            Text(
                mark + c.label,
                color = if (c.id == sv.lastChapterId) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth().clickable { sv.openChapter(c) }.padding(vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun Reader(sv: SourcesViewModel, pages: List<String>) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { TextButton(onClick = sv::closeReader) { Text("← إغلاق الفصل") } }
        items(pages) { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Button(
                onClick = sv::nextChapter,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            ) { Text("الفصل التالي ▶") }
        }
    }
}
