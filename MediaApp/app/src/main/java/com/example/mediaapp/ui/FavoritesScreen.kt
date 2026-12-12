package com.example.mediaapp.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.mediaapp.data.Fav
import com.example.mediaapp.data.Favorites

@Composable
fun FavoritesScreen(onOpen: (Fav) -> Unit) {
    var filter by remember { mutableStateOf("all") }
    val all = Favorites.items
    val shown = if (filter == "all") all else all.filter { it.kind == filter }

    Column(Modifier.fillMaxSize().padding(top = 36.dp)) {
        Text(
            "المفضلة",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "all" to "الكل", "tmdb" to "أفلام ومسلسلات", "stremio" to "إضافات",
                "server" to "سيرفرات", "manga" to "مانغا",
            ).forEach { (k, l) ->
                FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(l) })
            }
        }
        if (shown.isEmpty()) {
            Text(
                "لا يوجد شيء هنا بعد. اضغط ♡ داخل أي عنوان لإضافته.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(16.dp),
            )
        }
        LazyColumn {
            items(shown.chunked(3)) { row ->
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { f -> PosterTile(f.title, f.poster, Modifier.weight(1f)) { onOpen(f) } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
