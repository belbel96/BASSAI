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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.mediaapp.ServersViewModel
import com.example.mediaapp.data.Fav
import com.example.mediaapp.data.MediaServers
import com.example.mediaapp.data.PlayRequest
import com.example.mediaapp.data.ServerAccount
import com.example.mediaapp.data.SrvItem
import kotlinx.serialization.json.Json

@Composable
fun ServersScreen(sv: ServersViewModel, onPlay: (PlayRequest) -> Unit) {
    val acc = sv.current
    val opened = sv.opened
    when {
        acc == null -> LoginScreen(sv)
        opened != null -> ServerItemScreen(sv, acc, opened, onPlay)
        else -> LibraryScreen(sv, acc)
    }
}

@Composable
private fun LoginScreen(sv: ServersViewModel) {
    var kind by remember { mutableStateOf("jellyfin") }
    var url by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("سيرفرات الوسائط", style = MaterialTheme.typography.headlineSmall)
        Text(
            "اربط سيرفر Jellyfin أو Emby الخاص بك لتصفح مكتبتك ومشاهدتها مع الترجمة.",
            style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = kind == "jellyfin", onClick = { kind = "jellyfin" }, label = { Text("Jellyfin") })
            FilterChip(selected = kind == "emby", onClick = { kind = "emby" }, label = { Text("Emby") })
        }
        OutlinedTextField(
            value = url, onValueChange = { url = it },
            label = { Text("عنوان السيرفر (مثال: 192.168.1.10:8096)") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = user, onValueChange = { user = it },
            label = { Text("اسم المستخدم") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = pw, onValueChange = { pw = it },
            label = { Text("كلمة المرور") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { sv.login(kind, url, user, pw) },
            enabled = !sv.busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("تسجيل الدخول") }
        if (sv.busy) CircularProgressIndicator()
        sv.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (sv.accounts.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("حساباتك المحفوظة", style = MaterialTheme.typography.titleMedium)
            sv.accounts.forEach { a ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(a.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { sv.select(a) }) { Text("فتح") }
                        TextButton(onClick = { sv.remove(a) }) { Text("حذف") }
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(sv: ServersViewModel, acc: ServerAccount) {
    var query by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(top = 28.dp)) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = sv::leave) { Text("← تبديل السيرفر") }
            Text(acc.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("ابحث في مكتبتك…") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { sv.loadItems(query) }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        if (sv.busy) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally).padding(8.dp))
        sv.message?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp)) }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(110.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            gridItems(sv.items) { item ->
                PosterTile(item.name, MediaServers.poster(acc, item.id)) { sv.open(item) }
            }
        }
    }
}

@Composable
private fun ServerItemScreen(
    sv: ServersViewModel,
    acc: ServerAccount,
    item: SrvItem,
    onPlay: (PlayRequest) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(onClick = sv::close) { Text("← رجوع") }
        Row {
            AsyncImage(
                model = MediaServers.poster(acc, item.id),
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.width(110.dp).height(165.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(item.name, style = MaterialTheme.typography.titleLarge)
                Text(item.overview ?: "", style = MaterialTheme.typography.bodySmall, maxLines = 8)
            }
        }
        FavButton(
            Fav(
                "server", "${acc.baseUrl}:${item.id}", item.name, MediaServers.poster(acc, item.id),
                Json.encodeToString(SrvItem.serializer(), item),
            )
        )
        if (sv.busy) CircularProgressIndicator()
        sv.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (item.type == "Series") {
            Text("الحلقات", style = MaterialTheme.typography.titleMedium)
            sv.episodes.forEach { ep ->
                OutlinedButton(
                    onClick = { sv.play(ep, false, onPlay) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("▶ م${ep.season ?: 1} ح${ep.index ?: "؟"} — ${ep.name}", maxLines = 1)
                }
            }
        } else {
            Button(onClick = { sv.play(item, false, onPlay) }, modifier = Modifier.fillMaxWidth()) {
                Text("▶ تشغيل مباشر")
            }
            OutlinedButton(onClick = { sv.play(item, true, onPlay) }, modifier = Modifier.fillMaxWidth()) {
                Text("▶ تشغيل بتحويل HLS (تجريبي)")
            }
        }
    }
}
