package com.davoa.musiccollision.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.ui.components.BrassButton
import com.davoa.musiccollision.ui.components.PlayerIcon
import com.davoa.musiccollision.ui.components.PlayerIconView
import com.davoa.musiccollision.ui.components.SaloonHeader
import com.davoa.musiccollision.ui.components.VinylRecord
import com.davoa.musiccollision.ui.theme.Saloon

@Composable
fun LibraryScreen(
    botUsername: String,
    onBotUsernameChange: (String) -> Unit,
    onLoad: () -> Unit,
    loading: Boolean,
    tracks: List<Track>,
    covers: Map<String, String>,
    downloadingKey: String?,
    playback: PlaybackUi,
    onPlay: (Track) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onLogOut: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp)) {
            SaloonHeader(Modifier.align(Alignment.Center))
            Box(Modifier.align(Alignment.CenterEnd).padding(end = 4.dp)) {
                IconButton(onClick = { menuOpen = true }) {
                    Text("⋮", style = MaterialTheme.typography.headlineSmall, color = Saloon.ParchmentDark)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Выйти из Telegram") }, onClick = { menuOpen = false; onLogOut() })
                }
            }
        }

        // Bot picker
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedTextField(
                value = botUsername,
                onValueChange = onBotUsernameChange,
                label = { Text("Бот с музыкой") },
                placeholder = { Text("@username") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Saloon.Brass,
                    unfocusedBorderColor = Saloon.BrassDim,
                    focusedLabelColor = Saloon.Brass,
                    cursorColor = Saloon.Brass,
                ),
            )
            BrassButton(
                text = if (tracks.isEmpty()) "Найти" else "↻",
                onClick = onLoad,
                loading = loading,
                modifier = Modifier.width(96.dp),
            )
        }

        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                color = Saloon.Brass,
                trackColor = Saloon.Wood,
            )
        }

        Text(
            if (tracks.isEmpty()) "Пластинок пока нет" else "Пластинок на полке: ${tracks.size}",
            style = MaterialTheme.typography.labelSmall,
            color = Saloon.ParchmentDark,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(tracks, key = { it.key }) { track ->
                TrackRow(
                    track = track,
                    coverPath = covers[track.key],
                    isCurrent = playback.track?.key == track.key,
                    isPlaying = playback.isPlaying && playback.track?.key == track.key,
                    isDownloading = downloadingKey == track.key,
                    onClick = { onPlay(track) },
                )
            }
        }

        PlayerBar(
            playback = playback,
            coverPath = playback.track?.let { covers[it.key] },
            onToggle = onToggle,
            onNext = onNext,
            onPrevious = onPrevious,
            onSeek = onSeek,
        )
    }
}

@Composable
private fun TrackRow(
    track: Track,
    coverPath: String?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDownloading: Boolean,
    onClick: () -> Unit,
) {
    val border = if (isCurrent) Saloon.Brass else Saloon.WoodLight
    Row(
        Modifier
            .fillMaxWidth()
            .background(Saloon.Wood, RoundedCornerShape(6.dp))
            .border(BorderStroke(if (isCurrent) 2.dp else 1.dp, border), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center) {
            VinylRecord(size = 48.dp, spinning = isPlaying, coverPath = coverPath)
            if (isDownloading) CircularProgressIndicator(Modifier.size(48.dp), color = Saloon.Brass, strokeWidth = 3.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) Saloon.Brass else Saloon.Cream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (track.performer.isNotBlank()) {
                Text(
                    track.performer,
                    style = MaterialTheme.typography.bodySmall,
                    color = Saloon.ParchmentDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(track.durationText, style = MaterialTheme.typography.labelSmall, color = Saloon.ParchmentDark)
            if (track.localPath != null) {
                Text("● на полке", style = MaterialTheme.typography.labelSmall, color = Saloon.Whiskey)
            }
        }
    }
}

@Composable
private fun PlayerBar(
    playback: PlaybackUi,
    coverPath: String?,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val progress = if (playback.durationMs > 0) playback.positionMs.toFloat() / playback.durationMs else 0f

    Column(
        Modifier
            .fillMaxWidth()
            .background(Saloon.WoodDarkest)
            .border(BorderStroke(1.dp, Saloon.BrassDim))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            VinylRecord(size = 64.dp, spinning = playback.isPlaying, coverPath = coverPath)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    playback.track?.title ?: "Выбери пластинку",
                    style = MaterialTheme.typography.titleMedium,
                    color = Saloon.Cream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    playback.track?.performer?.ifBlank { null } ?: "Music Collision",
                    style = MaterialTheme.typography.bodySmall,
                    color = Saloon.ParchmentDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onPrevious) { PlayerIconView(PlayerIcon.PREVIOUS, Saloon.ParchmentDark, 22.dp) }
            Box(
                Modifier
                    .size(52.dp)
                    .background(Saloon.Burgundy, CircleShape)
                    .border(2.dp, Saloon.Brass, CircleShape)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                PlayerIconView(if (playback.isPlaying) PlayerIcon.PAUSE else PlayerIcon.PLAY, Saloon.Cream, 22.dp)
            }
            IconButton(onClick = onNext) { PlayerIconView(PlayerIcon.NEXT, Saloon.ParchmentDark, 22.dp) }
        }
        Slider(
            value = dragging ?: progress.coerceIn(0f, 1f),
            onValueChange = { dragging = it },
            onValueChangeFinished = { dragging?.let(onSeek); dragging = null },
            colors = SliderDefaults.colors(
                thumbColor = Saloon.Brass,
                activeTrackColor = Saloon.Whiskey,
                inactiveTrackColor = Saloon.WoodLight,
            ),
            modifier = Modifier.height(28.dp),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(playback.positionMs), style = MaterialTheme.typography.labelSmall, color = Saloon.ParchmentDark)
            Text(formatMs(playback.durationMs), style = MaterialTheme.typography.labelSmall, color = Saloon.ParchmentDark)
        }
    }
}

private fun formatMs(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}
