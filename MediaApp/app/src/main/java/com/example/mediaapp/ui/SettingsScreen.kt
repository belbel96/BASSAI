package com.example.mediaapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mediaapp.data.AppSettings

@Composable
fun SettingsScreen(onClose: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TextButton(onClick = onClose) { Text("← رجوع") }
        Text("الإعدادات", style = MaterialTheme.typography.headlineSmall)

        Text("المظهر", style = MaterialTheme.typography.titleMedium)
        Chips(
            listOf("cinema" to "سينمائي", "gold" to "ذهبي", "amoled" to "أسود AMOLED", "light" to "فاتح"),
            AppSettings.theme,
        ) { AppSettings.set("theme", it) }

        Text("الترجمة", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("تفعيل الترجمة تلقائيًا", modifier = Modifier.weight(1f))
            Switch(checked = AppSettings.subEnabled, onCheckedChange = { AppSettings.setSubEnabled(it) })
        }

        Text("لغة الترجمة المفضلة", style = MaterialTheme.typography.labelLarge)
        Chips(
            listOf("ar" to "العربية", "en" to "English", "fr" to "Français", "es" to "Español", "tr" to "Türkçe"),
            AppSettings.subLang,
        ) { AppSettings.set("subLang", it) }

        Text("حجم الخط", style = MaterialTheme.typography.labelLarge)
        Chips(
            listOf("small" to "صغير", "medium" to "متوسط", "large" to "كبير", "xlarge" to "كبير جدًا"),
            AppSettings.subSize,
        ) { AppSettings.set("subSize", it) }

        Text("لون الخط", style = MaterialTheme.typography.labelLarge)
        Chips(listOf("white" to "أبيض", "yellow" to "أصفر"), AppSettings.subColor) {
            AppSettings.set("subColor", it)
        }

        Text("الخلفية", style = MaterialTheme.typography.labelLarge)
        Chips(
            listOf("none" to "بدون", "shadow" to "ظل", "box" to "صندوق"),
            AppSettings.subBg,
        ) { AppSettings.set("subBg", it) }

        Text("معاينة", style = MaterialTheme.typography.labelLarge)
        SubtitlePreview()
    }
}

@Composable
private fun Chips(options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (key, label) ->
            FilterChip(selected = key == selected, onClick = { onSelect(key) }, label = { Text(label) })
        }
    }
}

@Composable
private fun SubtitlePreview() {
    val size = when (AppSettings.subSize) {
        "small" -> 14.sp
        "large" -> 24.sp
        "xlarge" -> 30.sp
        else -> 18.sp
    }
    val color = Color(AppSettings.colorInt())
    Box(
        Modifier.fillMaxWidth().height(120.dp).background(Color(0xFF3A3A44)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val textModifier = if (AppSettings.subBg == "box") {
            Modifier.padding(8.dp).background(Color(0xB0000000)).padding(horizontal = 8.dp, vertical = 2.dp)
        } else {
            Modifier.padding(8.dp)
        }
        Text(
            "هذا مثال على شكل الترجمة",
            color = color,
            style = TextStyle(
                fontSize = size,
                shadow = if (AppSettings.subBg == "shadow") Shadow(Color.Black, blurRadius = 6f) else null,
            ),
            modifier = textModifier,
        )
    }
}
