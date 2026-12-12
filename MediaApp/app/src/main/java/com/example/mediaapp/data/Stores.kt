package com.example.mediaapp.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** عنصر في المفضلة؛ payload هو JSON للعنصر الأصلي لإعادة فتحه. */
@Serializable
data class Fav(
    val kind: String, // tmdb | stremio | manga | server
    val key: String,
    val title: String,
    val poster: String?,
    val payload: String,
)

object Favorites {
    private lateinit var prefs: SharedPreferences
    private val ser = ListSerializer(Fav.serializer())

    var items by mutableStateOf<List<Fav>>(emptyList()); private set

    fun init(ctx: Context) {
        if (::prefs.isInitialized) return
        prefs = ctx.applicationContext.getSharedPreferences("favorites", Context.MODE_PRIVATE)
        items = try {
            Json.decodeFromString(ser, prefs.getString("list", "[]")!!)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun isFav(kind: String, key: String) = items.any { it.kind == kind && it.key == key }

    fun toggle(f: Fav) {
        items = if (isFav(f.kind, f.key)) items.filterNot { it.kind == f.kind && it.key == f.key }
        else listOf(f) + items
        prefs.edit().putString("list", Json.encodeToString(ser, items)).apply()
    }
}

/** يحفظ موضع المشاهدة لكل فيديو. */
class ResumeStore(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("resume", Context.MODE_PRIVATE)

    fun get(key: String): Long = p.getLong(key, 0L)

    fun save(key: String, pos: Long, dur: Long) {
        if (pos < 10_000) return
        if (dur > 0 && pos > dur * 0.95) p.edit().remove(key).apply()
        else p.edit().putLong(key, pos).apply()
    }
}

/** إعدادات المظهر والترجمة. */
object AppSettings {
    private lateinit var prefs: SharedPreferences

    var theme by mutableStateOf("cinema"); private set
    var subEnabled by mutableStateOf(true); private set
    var subLang by mutableStateOf("ar"); private set
    var subSize by mutableStateOf("medium"); private set
    var subColor by mutableStateOf("white"); private set
    var subBg by mutableStateOf("shadow"); private set

    fun init(ctx: Context) {
        if (::prefs.isInitialized) return
        prefs = ctx.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        theme = prefs.getString("theme", "cinema")!!
        subEnabled = prefs.getBoolean("subEnabled", true)
        subLang = prefs.getString("subLang", "ar")!!
        subSize = prefs.getString("subSize", "medium")!!
        subColor = prefs.getString("subColor", "white")!!
        subBg = prefs.getString("subBg", "shadow")!!
    }

    fun set(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
        when (key) {
            "theme" -> theme = value
            "subLang" -> subLang = value
            "subSize" -> subSize = value
            "subColor" -> subColor = value
            "subBg" -> subBg = value
        }
    }

    fun setSubEnabled(v: Boolean) {
        prefs.edit().putBoolean("subEnabled", v).apply()
        subEnabled = v
    }

    fun sizeFraction(): Float = when (subSize) {
        "small" -> 0.04f
        "large" -> 0.07f
        "xlarge" -> 0.09f
        else -> 0.0533f
    }

    fun colorInt(): Int = if (subColor == "yellow") 0xFFFFEB3B.toInt() else 0xFFFFFFFF.toInt()
}
