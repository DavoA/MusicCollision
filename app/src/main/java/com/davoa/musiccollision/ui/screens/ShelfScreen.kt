@file:OptIn(ExperimentalFoundationApi::class)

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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.SourceFilter
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.data.TrackSource
import com.davoa.musiccollision.ui.components.EqualizerBars
import com.davoa.musiccollision.ui.components.JukeButton
import com.davoa.musiccollision.ui.components.JukeField
import com.davoa.musiccollision.ui.components.NeonHeading
import com.davoa.musiccollision.ui.components.NeonSign
import com.davoa.musiccollision.ui.components.SelectorBadge
import com.davoa.musiccollision.ui.components.SourceEmblem
import com.davoa.musiccollision.ui.components.VinylRecord
import com.davoa.musiccollision.ui.components.chromeFrame
import com.davoa.musiccollision.ui.components.glow
import com.davoa.musiccollision.ui.components.neonOutline
import com.davoa.musiccollision.ui.components.pressable
import com.davoa.musiccollision.ui.components.rememberCover
import com.davoa.musiccollision.ui.components.rememberNeonColor
import com.davoa.musiccollision.ui.components.selectorCode
import com.davoa.musiccollision.ui.theme.Juke
import kotlinx.coroutines.launch
import kotlin.math.abs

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
    val gridState = rememberLazyGridState()
    val scrolled by remember { derivedStateOf { gridState.firstVisibleItemIndex > 0 } }
    val signScale by animateFloatAsState(if (scrolled) 0.75f else 1f, spring(stiffness = Spring.StiffnessLow), label = "sign")

    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        NeonSign(
            Modifier
                .padding(top = 10.dp, bottom = 4.dp)
                .graphicsLayer { scaleX = signScale; scaleY = signScale },
            subtitle = if (scrolled) null else "★ JUKEBOX · EST. 2026 ★",
        )

        when {
            totalCount == 0 && loading -> EmptyState("Заряжаем автомат пластинками…", spinning = true)
            totalCount == 0 && !hasBot && !hasYandex -> EmptyState(
                "Автомат пуст. Укажи бота с музыкой или войди в Яндекс в настройках.",
                action = "Открыть настройки",
                onAction = onOpenSettings,
            )
            totalCount == 0 -> EmptyState("Пока нет музыки")
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 4.dp, end = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (query.isBlank() && tracks.isNotEmpty()) {
                    item(key = "carousel", span = { GridItemSpan(maxLineSpan) }) {
                        CoverCarousel(tracks.take(40), covers, playback, onPlay, onOpenPlayer)
                    }
                }
                item(key = "controls", span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JukeField(
                            value = query,
                            onValueChange = onQueryChange,
                            label = "Найти пластинку",
                            leading = "⌕",
                        )
                        FilterRow(sourceFilter, onSourceFilter, hasYandex, totalCount, favorites.size)
                        AnimatedVisibility(loading, enter = fadeIn(), exit = fadeOut()) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = Juke.NeonCyan,
                                trackColor = Juke.NightRaised,
                            )
                        }
                    }
                }
                if (tracks.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            if (sourceFilter == SourceFilter.FAVORITES) "Отметь пластинки звёздочкой — они появятся здесь" else "Ничего не нашлось",
                            color = Juke.Mist,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                        )
                    }
                }
                itemsIndexed(tracks, key = { _, t -> t.key }) { index, track ->
                    val isCurrent = playback.track?.key == track.key
                    SelectionStrip(
                        track = track,
                        code = selectorCode(index),
                        index = index,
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
private fun EmptyState(text: String, spinning: Boolean = false, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Spacer(Modifier.height(20.dp))
        VinylRecord(size = 160.dp, spinning = spinning)
        Text(text, style = MaterialTheme.typography.titleMedium, color = Juke.Mist, textAlign = TextAlign.Center)
        if (action != null) JukeButton(action, onAction)
    }
}

// ---------------------------------------------------------------------------
// Cover-flow carousel at the top
// ---------------------------------------------------------------------------

@Composable
private fun CoverCarousel(
    tracks: List<Track>,
    covers: Map<String, String>,
    playback: PlaybackUi,
    onPlay: (Track) -> Unit,
    onOpenPlayer: () -> Unit,
) {
    val pager = rememberPagerState { tracks.size }
    val scope = rememberCoroutineScope()
    // Follow the playing record
    LaunchedEffect(playback.track?.key) {
        val i = tracks.indexOfFirst { it.key == playback.track?.key }
        if (i >= 0 && i != pager.currentPage) pager.animateScrollToPage(i)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val page = 168.dp
            HorizontalPager(
                state = pager,
                pageSize = PageSize.Fixed(page),
                contentPadding = PaddingValues(horizontal = (maxWidth - page) / 2),
                pageSpacing = 4.dp,
                modifier = Modifier.fillMaxWidth().height(200.dp),
            ) { i ->
                val offset = (pager.currentPage - i) + pager.currentPageOffsetFraction
                val dist = abs(offset).coerceAtMost(1.5f)
                val track = tracks[i]
                val isCurrent = playback.track?.key == track.key
                CoverCard(
                    track = track,
                    coverPath = covers[track.key],
                    spinning = isCurrent && playback.isPlaying,
                    recordOut = (1f - dist.coerceAtMost(1f)),
                    modifier = Modifier
                        .graphicsLayer {
                            rotationY = offset * 38f
                            scaleX = 1f - 0.22f * dist
                            scaleY = 1f - 0.22f * dist
                            alpha = 1f - 0.45f * dist
                            cameraDistance = 14f * density
                        }
                        .pressable({
                            if (i == pager.currentPage) {
                                if (isCurrent) onOpenPlayer() else onPlay(track)
                            } else {
                                scope.launch { pager.animateScrollToPage(i) }
                            }
                        }),
                )
            }
        }
        val shown = tracks.getOrNull(pager.currentPage)
        if (shown != null) {
            NeonHeading(
                shown.title,
                color = Juke.NeonAmber,
                size = 22.sp,
                modifier = Modifier.padding(top = 2.dp).basicMarquee(),
            )
            Text(
                shown.performer.ifBlank { "Неизвестный исполнитель" },
                style = MaterialTheme.typography.labelMedium,
                color = Juke.Mist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun CoverCard(track: Track, coverPath: String?, spinning: Boolean, recordOut: Float, modifier: Modifier = Modifier) {
    val cover = rememberCover(coverPath)
    Box(modifier.size(168.dp, 196.dp), contentAlignment = Alignment.TopCenter) {
        // record sliding up out of the sleeve when centred
        VinylRecord(
            size = 140.dp,
            spinning = spinning,
            coverPath = coverPath,
            modifier = Modifier.offset(y = (4 + 40 * (1f - recordOut)).dp),
        )
        Box(
            Modifier
                .padding(top = 52.dp)
                .size(144.dp)
                .shadow(16.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(Brush.linearGradient(listOf(Juke.Cherry, Juke.CherryDark)))
                .chromeFrame(8.dp, 3.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (cover != null) {
                Image(cover, null, Modifier.fillMaxSize().padding(3.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
            } else {
                Text("♪", fontSize = 56.sp, color = Juke.Cream.copy(alpha = 0.85f))
            }
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent, Color.Transparent))))
            SourceEmblem(track.source, 24.dp, Modifier.align(Alignment.BottomEnd).padding(6.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Filters
// ---------------------------------------------------------------------------

@Composable
private fun FilterRow(current: SourceFilter, onPick: (SourceFilter) -> Unit, hasYandex: Boolean, total: Int, favCount: Int) {
    val filters = SourceFilter.entries.filter { hasYandex || (it != SourceFilter.YANDEX && it != SourceFilter.TELEGRAM) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
        items(filters) { f ->
            NeonChip(
                text = when (f) {
                    SourceFilter.ALL -> "Все · $total"
                    SourceFilter.FAVORITES -> "★ Избранное · $favCount"
                    SourceFilter.TELEGRAM -> "Telegram"
                    SourceFilter.YANDEX -> "Яндекс"
                },
                selected = f == current,
                onClick = { onPick(f) },
                emblem = when (f) {
                    SourceFilter.TELEGRAM -> TrackSource.TELEGRAM
                    SourceFilter.YANDEX -> TrackSource.YANDEX
                    else -> null
                },
            )
        }
    }
}

@Composable
private fun NeonChip(text: String, selected: Boolean, onClick: () -> Unit, emblem: TrackSource?) {
    val color by animateColorAsState(if (selected) Juke.NeonPink else Juke.ChromeDark, label = "chip")
    val textColor by animateColorAsState(if (selected) Juke.Cream else Juke.Mist, label = "chipText")
    Row(
        Modifier
            .background(Juke.Night.copy(alpha = 0.7f), RoundedCornerShape(50))
            .then(if (selected) Modifier.neonOutline(color, 50.dp, 0.9f) else Modifier.border(1.dp, color, RoundedCornerShape(50)))
            .pressable(onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (emblem != null) {
            SourceEmblem(emblem, 16.dp)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium.copy(shadow = if (selected) glow(Juke.NeonPink, 12f) else null), color = textColor)
    }
}

// ---------------------------------------------------------------------------
// Jukebox title strip (one selection)
// ---------------------------------------------------------------------------

@Composable
private fun SelectionStrip(
    track: Track,
    code: String,
    index: Int,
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
    val neon by rememberNeonColor()

    // Cards flip in one after another
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, tween(450, delayMillis = (index % 12) * 50, easing = FastOutSlowInEasing))
    }
    // Pressing pushes the strip into the cabinet
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val push by animateFloatAsState(if (pressed) 1f else 0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "push")
    val lift by animateDpAsState(if (isCurrent) (-3).dp else 0.dp, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "lift")
    val shape = RoundedCornerShape(10.dp)

    Box(modifier) {
        Column(
            Modifier
                .graphicsLayer {
                    alpha = appear.value
                    rotationX = (1f - appear.value) * -70f
                    translationY = lift.toPx() + push * 4f
                    scaleX = 1f - push * 0.04f
                    scaleY = 1f - push * 0.04f
                    cameraDistance = 16f * density
                }
                .shadow(if (isCurrent) 14.dp else 6.dp, shape)
                .background(Brush.verticalGradient(listOf(Juke.Cream, Juke.CreamDark)), shape)
                .then(if (isCurrent) Modifier.neonOutline(neon, 10.dp, 1f) else Modifier.border(2.dp, Juke.chrome(), shape))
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
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SelectorBadge(code, lit = isCurrent)
                Spacer(Modifier.weight(1f))
                SourceEmblem(track.source, 18.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    if (isFavorite) "★" else "☆",
                    fontSize = 20.sp,
                    color = if (isFavorite) Juke.Cherry else Juke.InkSoft,
                    modifier = Modifier.pressable(onToggleFavorite),
                )
            }
            // red rule
            Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(2.dp).background(Juke.Cherry))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    if (isBuffering) {
                        CircularProgressIndicator(Modifier.size(12.dp), color = Juke.Cherry, strokeWidth = 2.dp)
                    } else {
                        EqualizerBars(isPlaying, color = Juke.Cherry, height = 12.dp)
                    }
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Juke.Ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (isCurrent) Modifier.basicMarquee() else Modifier,
                )
            }
            Text(
                track.performer.ifBlank { "Неизвестный исполнитель" },
                style = MaterialTheme.typography.labelMedium,
                color = Juke.Cherry,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(Modifier.padding(vertical = 6.dp).fillMaxWidth().height(2.dp).background(Juke.Cherry))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(track.durationText, style = MaterialTheme.typography.labelSmall, color = Juke.InkSoft)
                Spacer(Modifier.weight(1f))
                if (track.localPath != null) {
                    Text("● на телефоне", style = MaterialTheme.typography.labelSmall, color = Juke.InkSoft)
                }
            }
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
            containerColor = Juke.NightRaised,
        ) {
            MenuItem("▶  Играть сейчас") { menuOpen = false; onClick() }
            MenuItem("⤵  Играть следующей") { menuOpen = false; onPlayNext() }
            MenuItem("＋  В конец очереди") { menuOpen = false; onAddToQueue() }
            MenuItem(if (isFavorite) "☆  Убрать из избранного" else "★  В избранное") { menuOpen = false; onToggleFavorite() }
        }
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text, color = Juke.Cream, style = MaterialTheme.typography.titleSmall) }, onClick = onClick)
}
