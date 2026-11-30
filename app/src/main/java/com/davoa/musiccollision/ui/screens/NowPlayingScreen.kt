package com.davoa.musiccollision.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.QueueEntry
import com.davoa.musiccollision.RepeatMode
import com.davoa.musiccollision.ui.components.PlayerIcon
import com.davoa.musiccollision.ui.components.PlayerIconView
import com.davoa.musiccollision.ui.components.Turntable
import com.davoa.musiccollision.ui.components.VinylRecord
import com.davoa.musiccollision.ui.components.brassFrame
import com.davoa.musiccollision.ui.components.pressable
import com.davoa.musiccollision.ui.theme.Saloon
import com.davoa.musiccollision.ui.theme.TypewriterFont

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playback: PlaybackUi,
    coverPath: String?,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onQueueItem: (QueueEntry) -> Unit,
    onQueueRemove: (QueueEntry) -> Unit,
    covers: Map<String, String>,
) {
    var showQueue by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val pullDown = remember { mutableFloatStateOf(0f) }
    val progress = if (playback.durationMs > 0) playback.positionMs.toFloat() / playback.durationMs else 0f

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header: swipe down here to go back to the shelf
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { if (pullDown.floatValue > 120f) onClose(); pullDown.floatValue = 0f },
                        onDragCancel = { pullDown.floatValue = 0f },
                    ) { _, dy -> pullDown.floatValue += dy }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(44.dp).pressable(onClose), contentAlignment = Alignment.Center) {
                Text("⌄", style = MaterialTheme.typography.headlineSmall, color = Saloon.ParchmentDark)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("СЕЙЧАС ИГРАЕТ", style = MaterialTheme.typography.titleLarge, color = Saloon.Brass)
                Text(
                    if (playback.isBuffering) "ставим иглу…" else "33⅓ об/мин",
                    style = MaterialTheme.typography.labelSmall,
                    color = Saloon.ParchmentDark,
                )
            }
            Box(Modifier.size(44.dp).pressable({ showQueue = true }), contentAlignment = Alignment.Center) {
                PlayerIconView(PlayerIcon.QUEUE, Saloon.ParchmentDark, 24.dp)
            }
        }

        Spacer(Modifier.height(8.dp))
        Turntable(
            playing = playback.isPlaying,
            progress = progress,
            coverPath = coverPath,
            onTogglePlay = onToggle,
            onNext = onNext,
            onPrevious = onPrevious,
        )
        Spacer(Modifier.height(18.dp))

        // Title — slides when the track changes
        AnimatedContent(
            targetState = playback.track,
            transitionSpec = {
                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
            },
            contentKey = { it?.key },
            label = "title",
        ) { track ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    track?.title ?: "Выбери пластинку на полке",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Saloon.Cream,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    track?.performer?.ifBlank { null } ?: "Music Collision",
                    style = MaterialTheme.typography.titleMedium,
                    color = Saloon.ParchmentDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Slider(
            value = dragging ?: progress.coerceIn(0f, 1f),
            onValueChange = { dragging = it },
            onValueChangeFinished = { dragging?.let(onSeek); dragging = null },
            colors = SliderDefaults.colors(
                thumbColor = Saloon.Brass,
                activeTrackColor = Saloon.Whiskey,
                inactiveTrackColor = Saloon.WoodDarkest,
            ),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val shown = dragging?.let { (it * playback.durationMs).toLong() } ?: playback.positionMs
            Text(formatMs(shown), style = MaterialTheme.typography.labelMedium.copy(fontFamily = TypewriterFont), color = Saloon.ParchmentDark)
            Text(formatMs(playback.durationMs), style = MaterialTheme.typography.labelMedium.copy(fontFamily = TypewriterFont), color = Saloon.ParchmentDark)
        }

        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToggleIcon(PlayerIcon.SHUFFLE, playback.shuffle, onShuffle)
            SmallControl(PlayerIcon.PREVIOUS, onPrevious)
            BigPlayButton(playback.isPlaying, onToggle)
            SmallControl(PlayerIcon.NEXT, onNext)
            ToggleIcon(
                if (playback.repeat == RepeatMode.ONE) PlayerIcon.REPEAT_ONE else PlayerIcon.REPEAT,
                playback.repeat != RepeatMode.OFF,
                onRepeat,
            )
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showQueue) {
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
            containerColor = Saloon.WoodDark,
            contentColor = Saloon.Cream,
        ) {
            QueueSheet(playback.upNext, covers, onQueueItem, onQueueRemove)
        }
    }
}

@Composable
fun BigPlayButton(playing: Boolean, onClick: () -> Unit, size: Int = 76) {
    Box(
        Modifier
            .size(size.dp)
            .shadow(12.dp, CircleShape)
            .background(Brush.radialGradient(listOf(Saloon.Burgundy, androidx.compose.ui.graphics.Color(0xFF4A1414))), CircleShape)
            .brassFrame(corner = size * 3f, rivets = false)
            .pressable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(playing, label = "playPause") { isPlaying ->
            PlayerIconView(if (isPlaying) PlayerIcon.PAUSE else PlayerIcon.PLAY, Saloon.Cream, (size * 0.38f).dp)
        }
    }
}

@Composable
private fun SmallControl(icon: PlayerIcon, onClick: () -> Unit) {
    Box(Modifier.size(52.dp).pressable(onClick), contentAlignment = Alignment.Center) {
        PlayerIconView(icon, Saloon.Cream, 28.dp)
    }
}

@Composable
private fun ToggleIcon(icon: PlayerIcon, active: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(if (active) Saloon.Brass else Saloon.InkSoft, label = "toggle")
    Column(
        Modifier.size(48.dp).pressable(onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PlayerIconView(icon, color, 24.dp)
        AnimatedVisibility(active) {
            Box(Modifier.padding(top = 4.dp).size(4.dp).background(Saloon.Brass, CircleShape))
        }
    }
}

@Composable
private fun QueueSheet(
    upNext: List<QueueEntry>,
    covers: Map<String, String>,
    onPlay: (QueueEntry) -> Unit,
    onRemove: (QueueEntry) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Text("ДАЛЕЕ В ОЧЕРЕДИ", style = MaterialTheme.typography.titleLarge, color = Saloon.Brass)
        Spacer(Modifier.height(8.dp))
        if (upNext.isEmpty()) {
            Text("Очередь пуста", color = Saloon.ParchmentDark, modifier = Modifier.padding(vertical = 24.dp))
        }
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(upNext, key = { "${it.index}:${it.track.key}" }) { entry ->
                Row(
                    Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .background(Saloon.WoodDarkest.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .border(1.dp, Saloon.BrassDim.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .pressable({ onPlay(entry) })
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VinylRecord(size = 36.dp, spinning = false, coverPath = covers[entry.track.key])
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(entry.track.title, color = Saloon.Cream, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                        if (entry.track.performer.isNotBlank()) {
                            Text(entry.track.performer, color = Saloon.ParchmentDark, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Box(Modifier.size(36.dp).pressable({ onRemove(entry) }), contentAlignment = Alignment.Center) {
                        PlayerIconView(PlayerIcon.CLOSE, Saloon.InkSoft, 16.dp)
                    }
                }
            }
        }
    }
}

internal fun formatMs(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
