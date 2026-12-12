@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.example.mediaapp.ui

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.mediaapp.data.AppSettings
import com.example.mediaapp.data.PlayRequest
import com.example.mediaapp.data.ResumeStore
import kotlinx.coroutines.delay

private fun captionStyle(): CaptionStyleCompat {
    val fg = AppSettings.colorInt()
    return when (AppSettings.subBg) {
        "box" -> CaptionStyleCompat(fg, 0xB0000000.toInt(), 0, CaptionStyleCompat.EDGE_TYPE_NONE, 0, null)
        "none" -> CaptionStyleCompat(fg, 0, 0, CaptionStyleCompat.EDGE_TYPE_NONE, 0, null)
        else -> CaptionStyleCompat(
            fg, 0, 0, CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW, 0xFF000000.toInt(), null,
        )
    }
}

@Composable
fun PlayerScreen(req: PlayRequest, onClose: () -> Unit) {
    val context = LocalContext.current
    val resume = remember { ResumeStore(context) }

    val player = remember(req.key) {
        ExoPlayer.Builder(context).build().apply {
            val subs = req.subtitles.map {
                MediaItem.SubtitleConfiguration.Builder(Uri.parse(it.url))
                    .setMimeType(it.mime)
                    .setLanguage(it.language)
                    .setLabel(it.label)
                    .build()
            }
            setMediaItem(MediaItem.Builder().setUri(req.url).setSubtitleConfigurations(subs).build())

            val params = trackSelectionParameters.buildUpon()
            if (AppSettings.subEnabled) params.setPreferredTextLanguage(AppSettings.subLang)
            else params.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            trackSelectionParameters = params.build()

            prepare()
            val pos = resume.get(req.key)
            if (pos > 0) seekTo(pos)
            playWhenReady = true
        }
    }

    LaunchedEffect(player) {
        while (true) {
            delay(5000)
            if (player.isPlaying) resume.save(req.key, player.currentPosition, player.duration)
        }
    }

    DisposableEffect(player) {
        onDispose {
            resume.save(req.key, player.currentPosition, player.duration)
            player.release()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                setShowSubtitleButton(true)
                subtitleView?.apply {
                    setApplyEmbeddedStyles(false)
                    setFractionalTextSize(AppSettings.sizeFraction())
                    setStyle(captionStyle())
                }
            }
        },
    )
}
