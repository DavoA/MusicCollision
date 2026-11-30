@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.davoa.musiccollision.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.SourceFilter
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.data.TrackSource
import com.davoa.musiccollision.ui.components.BrassButton
import com.davoa.musiccollision.ui.components.EqualizerBars
import com.davoa.musiccollision.ui.components.SaloonField
import com.davoa.musiccollision.ui.components.SaloonHeader
import com.davoa.musiccollision.ui.components.SourceEmblem
import com.davoa.musiccollision.ui.components.VinylRecord
import com.davoa.musiccollision.ui.components.brassFrame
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
    favorites: Set<String>,
    onToggleFavorite: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val listState = rememberLazyListState()
    // The header shrinks and the search hides as you scroll down
    val collapsed by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40 } }
    val headerScale by animateFloatAsState(if (collapsed) 0.82f else 1f, spring(stiffness = Spring.StiffnessLow), label = "hdr")

    Column(Modifier.fillMaxSize()) {
        SaloonHeader(
            Modifier
                .padding(top = 12.dp, bottom = 6.dp)
                .graphicsLayer { scaleX = headerScale; scaleY = headerScale },
        )

        AnimatedVisibility(
            visible = totalCount > 0 && (!collapsed || query.isNotBlank()),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            SaloonField(
                value = query,
                onValueChange = onQueryChange,
                label = "Найти пластинку",
                leading = "⌕",
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        if (totalCount > 0) {
            val filters = SourceFilter.entries.filter { hasYandex || (it != SourceFilter.YANDEX && it != SourceFilter.TELEGRAM) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filters) { f ->
                    FilterChipSaloon(
                        text = when (f) {
                            SourceFilter.ALL -> "Все · $totalCount"
                            SourceFilter.FAVORITES -> "★ Избранное · ${favorites.size}"
                            SourceFilter.TELEGRAM -> "Telegram"
                            SourceFilter.YANDEX -> "Яндекс"
                        },
                        selected = f == sourceFilter,
                        onClick = { onSourceFilter(f) },
                        emblem = when (f) {
                            SourceFilter.TELEGRAM -> TrackSource.TELEGRAM
                            SourceFilter.YANDEX -> TrackSource.YANDEX
                            else -> null
                        },
                    )
                }
            }
        }
        AnimatedVisibility(loading) {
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
            totalCount == 0 -> EmptyShelf("Пока нет музыки")
            tracks.isEmpty() -> EmptyShelf(
                if (sourceFilter == SourceFilter.FAVORITES) "Отметь треки звёздочкой — они появятся здесь" else "Ничего не нашлось",
            )
            else -> LazyColumn(
                Modifier.weight(1f),
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val current = playback.track
                if (current != null && query.isBlank()) {
                    item(key = "hero") {
                        NowSpinningHero(current, covers[current.key], playback.isPlaying, onOpenPlayer, Modifier.animateItem())
                    }
                }
                itemsIndexed(tracks, key = { _, t -> t.key }) { index, track ->
                    val isCurrent = playback.track?.key == track.key
                    SleeveRow(
                        track = track,
                        index = index,
                        coverPath = covers[track.key],
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && playback.isPlaying,
                        isBuffering = isCurrent && playback.isBuffering,
                        isFavorite = track.key in favorites,
                        onClick = { onPlay(track) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        onPlayNext = { onPlayNext(track) },
                        onAddToQueue = { onAddToQueue(track) },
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

/** Big "now spinning" card at the top of the shelf — tap to open the player. */
@Composable
private fun NowSpinningHero(track: Track, coverPath: String?, playing: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val cover = rememberCover(coverPath)
    Box(
        modifier
            .fillMaxWidth()
            .height(124.dp)
            .shadow(14.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(Saloon.WoodDarkest)
            .pressable(onOpen),
    ) {
        if (cover != null) {
            Image(
                cover, null,
                Modifier.fillMaxSize().graphicsLayer { alpha = 0.35f; scaleX = 1.4f; scaleY = 1.4f },
                contentScale = ContentScale.Crop,
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    listOf(Saloon.WoodDarkest.copy(alpha = 0.95f), Saloon.Burgundy.copy(alpha = 0.55f), Saloon.WoodDarkest.copy(alpha = 0.7f)),
                ),
            ),
        )
        Row(Modifier.fillMaxSize().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            VinylRecord(size = 96.dp, spinning = playing, coverPath = coverPath)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EqualizerBars(playing, height = 12.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(if (playing) "СЕЙЧАС КРУТИТСЯ" else "НА ПАУЗЕ", style = MaterialTheme.typography.labelSmall, color = Saloon.Brass)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Saloon.Cream,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SourceEmblem(track.source, 14.dp)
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
            Text("›", fontSize = 30.sp, color = Saloon.Brass)
        }
        Box(Modifier.fillMaxSize().brassFrame(corner = 40f, rivets = true))
    }
}

/** A record sleeve; the record slides out of it when it is the current track. Long press — menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SleeveRow(
    track: Track,
    index: Int,
    coverPath: String?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }

    // Staggered slide-in when the shelf fills up
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(durationMillis = 420, delayMillis = index.coerceAtMost(10) * 45, easing = FastOutSlowInEasing))
    }
    // Press: the sleeve tilts like a record pulled from a crate
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val tilt by animateFloatAsState(if (pressed) -8f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "tilt")
    val press by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "press")

    val recordOut by animateDpAsState(
        if (isCurrent) 28.dp else 10.dp,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "recordOut",
    )
    val glow by animateFloatAsState(if (isCurrent) 1f else 0f, tween(500), label = "glow")
    val cover = rememberCover(coverPath)
    val shape = RoundedCornerShape(14.dp)

    Box(modifier) {
        Row(
            Modifier
                .graphicsLayer {
                    alpha = appear.value
                    translationX = (1f - appear.value) * 120f
                    rotationX = tilt
                    scaleX = press
                    scaleY = press
                    cameraDistance = 12f * density
                }
                .fillMaxWidth()
                .shadow(if (isCurrent) 12.dp else 5.dp, shape)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            mix(Saloon.WoodDarkest.copy(alpha = 0.78f), Saloon.Burgundy.copy(alpha = 0.6f), glow),
                            Saloon.WoodDarkest.copy(alpha = 0.6f),
                        ),
                    ),
                    shape,
                )
                .drawBehind {
                    for (i in 1..3) {
                        val y = size.height * i / 4f
                        drawLine(Saloon.Wood.copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y + 4f), 1f)
                    }
                }
                .border(if (isCurrent) 1.5.dp else 1.dp, if (isCurrent) Saloon.Brass else Saloon.BrassDim.copy(alpha = 0.3f), shape)
                .combinedClickable(
                    interactionSource = source,
                    indication = null,
                    onClick = onClick,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuOpen = true
                    },
                )
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.width(58.dp + 32.dp).height(58.dp)) {
                VinylRecord(
                    size = 54.dp,
                    spinning = isPlaying,
                    coverPath = coverPath,
                    modifier = Modifier.align(Alignment.CenterStart).offset(x = recordOut + 2.dp),
                )
                Box(
                    Modifier
                        .size(58.dp)
                        .shadow(7.dp, RoundedCornerShape(3.dp))
                        .clip(RoundedCornerShape(3.dp))
                        .background(Brush.linearGradient(listOf(Saloon.Burgundy, Color(0xFF4E1818))))
                        .border(1.dp, Saloon.Brass.copy(alpha = 0.6f), RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (cover != null) {
                        Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Text("★", color = Saloon.Brass, style = MaterialTheme.typography.headlineSmall)
                    }
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent, Color.Black.copy(alpha = 0.25f))),
                        ),
                    )
                    SourceEmblem(track.source, 18.dp, Modifier.align(Alignment.BottomEnd).padding(3.dp))
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrent) {
                        EqualizerBars(isPlaying, height = 12.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isCurrent) Saloon.Brass else Saloon.Cream,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (isCurrent) Modifier.basicMarquee() else Modifier,
                    )
                }
                Text(
                    track.performer.ifBlank { "Неизвестный исполнитель" },
                    style = MaterialTheme.typography.bodySmall,
                    color = Saloon.ParchmentDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (track.localPath != null) {
                    Text("● сохранено на телефоне", style = MaterialTheme.typography.labelSmall, color = Saloon.Whiskey)
                }
            }
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                FavoriteStar(isFavorite, onToggleFavorite)
                if (isBuffering) {
                    CircularProgressIndicator(Modifier.size(14.dp), color = Saloon.Brass, strokeWidth = 2.dp)
                } else {
                    Text(
                        track.durationText,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = TypewriterFont),
                        color = Saloon.ParchmentDark,
                    )
                }
            }
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = Saloon.WoodDark,
        ) {
            MenuItem("▶  Играть сейчас") { menuOpen = false; onClick() }
            MenuItem("⤵  Играть следующим") { menuOpen = false; onPlayNext() }
            MenuItem("＋  В конец очереди") { menuOpen = false; onAddToQueue() }
            MenuItem(if (isFavorite) "☆  Убрать из избранного" else "★  В избранное") { menuOpen = false; onToggleFavorite() }
        }
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text, color = Saloon.Cream, style = MaterialTheme.typography.titleSmall) }, onClick = onClick)
}

/** Star that pops when toggled. */
@Composable
fun FavoriteStar(active: Boolean, onToggle: () -> Unit, size: Int = 22) {
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(active) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        scale.snapTo(0.5f)
        scale.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
    }
    val color by animateColorAsState(if (active) Saloon.Brass else Saloon.InkSoft, label = "star")
    Text(
        if (active) "★" else "☆",
        color = color,
        fontSize = size.sp,
        modifier = Modifier
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .pressable(onToggle)
            .padding(2.dp),
    )
}

@Composable
private fun FilterChipSaloon(text: String, selected: Boolean, onClick: () -> Unit, emblem: TrackSource? = null) {
    val bg by animateColorAsState(if (selected) Saloon.Burgundy else Saloon.WoodDarkest.copy(alpha = 0.6f), label = "chipBg")
    val fg by animateColorAsState(if (selected) Saloon.Cream else Saloon.ParchmentDark, label = "chipFg")
    val border by animateColorAsState(if (selected) Saloon.Brass else Saloon.BrassDim.copy(alpha = 0.5f), label = "chipBorder")
    Row(
        Modifier
            .shadow(if (selected) 6.dp else 0.dp, RoundedCornerShape(50))
            .background(bg, RoundedCornerShape(50))
            .border(1.dp, border, RoundedCornerShape(50))
            .pressable(onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emblem != null) {
            SourceEmblem(emblem, 16.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

internal fun mix(a: Color, b: Color, t: Float) = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = a.alpha + (b.alpha - a.alpha) * t,
)
