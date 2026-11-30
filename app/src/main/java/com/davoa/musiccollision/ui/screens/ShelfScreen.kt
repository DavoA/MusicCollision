package com.davoa.musiccollision.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.data.TrackSource
import com.davoa.musiccollision.SourceFilter
import androidx.compose.animation.animateColorAsState
import com.davoa.musiccollision.ui.components.BrassButton
import com.davoa.musiccollision.ui.components.SaloonField
import com.davoa.musiccollision.ui.components.SaloonHeader
import com.davoa.musiccollision.ui.components.SectionTitle
import com.davoa.musiccollision.ui.components.VinylRecord
import com.davoa.musiccollision.ui.components.pressable
import com.davoa.musiccollision.ui.components.rememberCover
import com.davoa.musiccollision.ui.theme.Saloon
import com.davoa.musiccollision.ui.theme.TypewriterFont

@Composable
fun ShelfScreen(
    tracks: List<Track>,
    totalCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    loading: Boolean,
    hasBot: Boolean,
    covers: Map<String, String>,
    playback: PlaybackUi,
    onPlay: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    sourceFilter: SourceFilter,
    onSourceFilter: (SourceFilter) -> Unit,
    hasYandex: Boolean,
) {
    Column(Modifier.fillMaxSize()) {
        SaloonHeader(Modifier.padding(top = 14.dp, bottom = 10.dp))
        SectionTitle(
            if (totalCount == 0) "Полка" else "Полка · $totalCount",
            Modifier.padding(horizontal = 16.dp),
        )
        if (totalCount > 0) {
            SaloonField(
                value = query,
                onValueChange = onQueryChange,
                label = "Найти пластинку",
                leading = "⌕",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (totalCount > 0 && hasYandex) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SourceFilter.entries.forEach { f ->
                    FilterChipSaloon(
                        text = when (f) {
                            SourceFilter.ALL -> "Все"
                            SourceFilter.TELEGRAM -> "Telegram"
                            SourceFilter.YANDEX -> "Яндекс"
                        },
                        selected = f == sourceFilter,
                        onClick = { onSourceFilter(f) },
                    )
                }
            }
        }
        if (loading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                color = Saloon.Brass,
                trackColor = Saloon.WoodDarkest,
            )
        }

        when {
            totalCount == 0 && loading -> EmptyShelf("Перебираем пластинки…", spinning = true)
            totalCount == 0 && !hasBot && !hasYandex -> EmptyShelf(
                "Полка пуста. Укажи бота с музыкой или войди в Яндекс в настройках.",
                action = "Открыть настройки",
                onAction = onOpenSettings,
            )
            totalCount == 0 -> EmptyShelf("В чате с ботом пока нет музыки")
            tracks.isEmpty() -> EmptyShelf("Ничего не нашлось")
            else -> LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(tracks, key = { _, t -> t.key }) { index, track ->
                    val isCurrent = playback.track?.key == track.key
                    SleeveRow(
                        track = track,
                        index = index,
                        coverPath = covers[track.key],
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && playback.isPlaying,
                        isBuffering = isCurrent && playback.isBuffering,
                        onClick = { onPlay(track) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyShelf(text: String, spinning: Boolean = false, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        VinylRecord(size = 150.dp, spinning = spinning)
        Text(text, style = MaterialTheme.typography.titleMedium, color = Saloon.ParchmentDark, textAlign = TextAlign.Center)
        if (action != null) BrassButton(action, onAction)
    }
}

/** A record sleeve; the record slides out of it when it is the current track. */
@Composable
private fun SleeveRow(
    track: Track,
    index: Int,
    coverPath: String?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Staggered appearance when the shelf first fills up
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(durationMillis = 350, delayMillis = (index.coerceAtMost(12)) * 40))
    }
    val recordOut by animateDpAsState(
        if (isCurrent) 26.dp else 10.dp,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "recordOut",
    )
    val cover = rememberCover(coverPath)
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier
            .graphicsLayer {
                alpha = appear.value
                translationY = (1f - appear.value) * 40f
            }
            .fillMaxWidth()
            .shadow(if (isCurrent) 10.dp else 4.dp, shape)
            .background(
                Brush.horizontalGradient(
                    if (isCurrent) listOf(Saloon.Burgundy.copy(alpha = 0.55f), Saloon.WoodDarkest.copy(alpha = 0.85f))
                    else listOf(Saloon.WoodDarkest.copy(alpha = 0.75f), Saloon.WoodDarkest.copy(alpha = 0.55f)),
                ),
                shape,
            )
            .border(if (isCurrent) 1.5.dp else 1.dp, if (isCurrent) Saloon.Brass else Saloon.BrassDim.copy(alpha = 0.35f), shape)
            .pressable(onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // sleeve + record peeking out
        Box(Modifier.width(56.dp + 30.dp).height(56.dp)) {
            VinylRecord(
                size = 52.dp,
                spinning = isPlaying,
                coverPath = coverPath,
                modifier = Modifier.align(Alignment.CenterStart).offset(x = recordOut + 2.dp),
            )
            Box(
                Modifier
                    .size(56.dp)
                    .shadow(6.dp, RoundedCornerShape(3.dp))
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.linearGradient(listOf(Saloon.Burgundy, Color(0xFF5E1E1E))))
                    .border(1.dp, Saloon.Brass.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (cover != null) {
                    Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Text("★", color = Saloon.Brass, style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) Saloon.Brass else Saloon.Cream,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                SourceBadge(track.source)
                Spacer(Modifier.width(6.dp))
                Text(
                    track.performer.ifBlank { "Неизвестный исполнитель" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Saloon.ParchmentDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            if (isBuffering) {
                CircularProgressIndicator(Modifier.size(16.dp), color = Saloon.Brass, strokeWidth = 2.dp)
            } else {
                Text(track.durationText, style = MaterialTheme.typography.labelMedium.copy(fontFamily = TypewriterFont), color = Saloon.ParchmentDark)
            }
            if (track.localPath != null) {
                Text("● на полке", style = MaterialTheme.typography.labelSmall, color = Saloon.Whiskey)
            }
        }
    }
}

@Composable
private fun FilterChipSaloon(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Saloon.Burgundy else Saloon.WoodDarkest.copy(alpha = 0.6f), label = "chipBg")
    val fg by animateColorAsState(if (selected) Saloon.Cream else Saloon.ParchmentDark, label = "chipFg")
    Box(
        Modifier
            .background(bg, RoundedCornerShape(50))
            .border(1.dp, if (selected) Saloon.Brass else Saloon.BrassDim.copy(alpha = 0.5f), RoundedCornerShape(50))
            .pressable(onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

/** Small tag showing where the track comes from. */
@Composable
fun SourceBadge(source: TrackSource) {
    val (label, color) = when (source) {
        TrackSource.TELEGRAM -> "TG" to Color(0xFF3E7CA8)
        TrackSource.YANDEX -> "Я" to Color(0xFFD9A400)
    }
    Box(
        Modifier
            .background(color.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Saloon.Ink)
    }
}
