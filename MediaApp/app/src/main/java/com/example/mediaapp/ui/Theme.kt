package com.example.mediaapp.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.mediaapp.data.AppSettings

/** ثيمات التطبيق: سينمائي (أحمر)، ذهبي، أسود AMOLED، فاتح. */
@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val scheme = when (AppSettings.theme) {
        "gold" -> darkColorScheme(
            primary = Color(0xFFD4AF37), onPrimary = Color.Black,
            secondary = Color(0xFFB8860B),
            background = Color(0xFF0D0B08), surface = Color(0xFF17130C),
            surfaceVariant = Color(0xFF241D10),
            onBackground = Color(0xFFF3E9D2), onSurface = Color(0xFFF3E9D2),
        )
        "amoled" -> darkColorScheme(
            primary = Color(0xFF4FC3F7), onPrimary = Color.Black,
            background = Color.Black, surface = Color(0xFF0A0A0A),
            surfaceVariant = Color(0xFF151515),
        )
        "light" -> lightColorScheme(
            primary = Color(0xFFC62828),
            background = Color(0xFFFAF7F2), surface = Color.White,
        )
        else -> darkColorScheme(
            primary = Color(0xFFE50914), onPrimary = Color.White,
            secondary = Color(0xFFF5C518),
            background = Color(0xFF0B0B10), surface = Color(0xFF14141C),
            surfaceVariant = Color(0xFF1E1E29),
            onBackground = Color(0xFFF2F2F5), onSurface = Color(0xFFF2F2F5),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}
