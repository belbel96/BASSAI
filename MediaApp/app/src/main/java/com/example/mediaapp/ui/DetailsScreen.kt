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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.mediaapp.MediaViewModel
import com.example.mediaapp.data.Fav
import com.example.mediaapp.data.MediaItem
import kotlinx.serialization.json.Json

@Composable
fun DetailsScreen(vm: MediaViewModel, item: MediaItem) {
    var label by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var sub by remember { mutableStateOf("") }
    val bg = MaterialTheme.colorScheme.background

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Box(Modifier.fillMaxWidth().height(240.dp)) {
            AsyncImage(
                model = item.backdropUrl ?: item.posterUrl,
                contentDescription = item.displayTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, bg)))
            )
            Text(
                item.displayTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
            )
        }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "★ %.1f".format(item.voteAverage),
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                )
                FavButton(
                    Fav(
                        "tmdb", item.id.toString(), item.displayTitle, item.posterUrl,
                        Json.encodeToString(MediaItem.serializer(), item),
                    )
                )
            }
            Text(item.overview?.ifBlank { "لا يوجد وصف." } ?: "لا يوجد وصف.")

            Spacer(Modifier.height(8.dp))
            Text("المصادر", style = MaterialTheme.typography.titleMedium)

            if (vm.sources.isEmpty()) {
                Text("لم تضف أي مصدر بعد.", style = MaterialTheme.typography.bodySmall)
            }
            vm.sources.forEach { s ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { vm.playSource(s) }, modifier = Modifier.weight(1f)) {
                        Text("▶ ${s.label}" + if (s.subtitleUrl != null) "  (مع ترجمة)" else "")
                    }
                    TextButton(onClick = { vm.removeSource(s) }) { Text("حذف") }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("إضافة مصدر (رابط فيديو مباشر mp4 / m3u8 / mpd)", style = MaterialTheme.typography.labelLarge)
            OutlinedTextField(
                value = label, onValueChange = { label = it },
                label = { Text("الاسم (مثلًا: 1080p)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = url, onValueChange = { url = it },
                label = { Text("رابط الفيديو https://…") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = sub, onValueChange = { sub = it },
                label = { Text("رابط الترجمة srt / vtt (اختياري)") },
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedButton(
                onClick = { vm.addSource(label, url, sub); label = ""; url = ""; sub = "" },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("حفظ المصدر") }

            TextButton(onClick = vm::closeDetails) { Text("رجوع") }
        }
    }
}
