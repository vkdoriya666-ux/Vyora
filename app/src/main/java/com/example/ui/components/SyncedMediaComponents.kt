package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import android.media.MediaPlayer
import com.example.core.MediaHelper
import com.example.core.VoiceNoteHelper
import com.example.data.model.MediaAsset
import com.example.ui.theme.CyanHighlight
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ObsidianSurface
import kotlinx.coroutines.launch

@Composable
fun SyncedMediaImage(
    assetId: String,
    fetchAsset: suspend (String) -> MediaAsset?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    var bitmap by remember(assetId) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(assetId) { mutableStateOf(false) }

    LaunchedEffect(assetId) {
        if (assetId.isBlank()) return@LaunchedEffect
        val asset = fetchAsset(assetId)
        val decoded = asset?.dataBase64?.let { MediaHelper.decodeBase64ToBitmap(it) }
        if (decoded != null) {
            bitmap = decoded
        } else {
            failed = true
        }
    }

    val currentBitmap = bitmap
    when {
        currentBitmap != null -> Image(
            bitmap = currentBitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
        failed -> Box(
            modifier = modifier.background(ObsidianSurface),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Media unavailable",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        else -> Box(
            modifier = modifier.background(ObsidianSurface),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = CyanHighlight
            )
        }
    }
}

@Composable
fun SyncedVoiceNotePlayer(
    assetId: String,
    durationMs: Long,
    fetchAsset: suspend (String) -> MediaAsset?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isPlaying by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(assetId) {
        onDispose {
            runCatching { player?.release() }
            player = null
            isPlaying = false
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ElectricViolet.copy(alpha = 0.18f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(
            onClick = {
                if (isPlaying) {
                    runCatching { player?.stop(); player?.release() }
                    player = null
                    isPlaying = false
                } else {
                    errorMsg = null
                    isLoading = true
                    runCatching { player?.stop(); player?.release() }
                    player = null
                    scope.launch {
                        val asset = fetchAsset(assetId)
                        isLoading = false
                        if (asset == null || asset.dataBase64.isBlank()) {
                            errorMsg = "Audio unavailable"
                            return@launch
                        }
                        runCatching { player?.stop(); player?.release() }
                        player = MediaHelper.playBase64Audio(
                            context = context,
                            base64 = asset.dataBase64,
                            onComplete = {
                                isPlaying = false
                                player = null
                            },
                            onError = { msg ->
                                errorMsg = msg
                                isPlaying = false
                                player = null
                            }
                        )
                        isPlaying = player != null
                    }
                }
            },
            modifier = Modifier.size(48.dp)
        ) {
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = CyanHighlight)
                isPlaying -> Icon(Icons.Rounded.Stop, contentDescription = "Stop voice note", tint = CyanHighlight)
                else -> Icon(Icons.Rounded.PlayArrow, contentDescription = "Play voice note", tint = CyanHighlight)
            }
        }
        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            text = errorMsg ?: if (isPlaying) "Playing • ${VoiceNoteHelper.formatDuration(durationMs)}" else "Voice note • ${VoiceNoteHelper.formatDuration(durationMs)}",
            style = MaterialTheme.typography.labelMedium,
            color = if (errorMsg != null) MaterialTheme.colorScheme.error else Color.White
        )
    }
}
