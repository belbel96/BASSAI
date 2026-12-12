package com.example.mediaapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.mediaapp.MediaViewModel
import com.example.mediaapp.data.MediaItem

@Composable
fun HomeScreen(vm: MediaViewModel, onSettings: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val results = vm.searchResults
    val hero = vm.movies.firstOrNull { it.backdropUrl != null }

    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 36.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; vm.search(it) },
                    placeholder = { Text("ابحث عن فيلم أو مسلسل…") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onSettings) { Text("⚙", style = MaterialTheme.typography.titleLarge) }
            }
        }
        if (vm.loading) item {
            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        vm.error?.let { err ->
            item { Text(err, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
        }
        if (results != null) {
            items(results.chunked(3)) { row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { PosterTile(it.displayTitle, it.posterUrl, Modifier.weight(1f)) { vm.open(it) } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        } else {
            if (hero != null) item { Hero(hero) { vm.open(hero) } }
            item { Section("أفلام رائجة", vm.movies) { vm.open(it) } }
            item { Section("مسلسلات رائجة", vm.series) { vm.open(it) } }
        }
    }
}

@Composable
private fun Hero(item: MediaItem, onClick: () -> Unit) {
    val bg = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxWidth().height(260.dp)) {
        AsyncImage(
            model = item.backdropUrl,
            contentDescription = item.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, bg)))
        )
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text(
                item.displayTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
            )
            Text("★ %.1f".format(item.voteAverage), color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onClick) { Text("▶ التفاصيل") }
        }
    }
}

@Composable
private fun Section(title: String, items: List<MediaItem>, onClick: (MediaItem) -> Unit) {
    Column(Modifier.padding(bottom = 12.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items) { PosterTile(it.displayTitle, it.posterUrl, Modifier.width(120.dp)) { onClick(it) } }
        }
    }
}
