@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.davoa.musiccollision.ui.modern

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import com.davoa.musiccollision.AccountUi
import com.davoa.musiccollision.AppTheme
import com.davoa.musiccollision.BuildConfig
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.QueueEntry
import com.davoa.musiccollision.RepeatMode
import com.davoa.musiccollision.SleepTimerUi
import com.davoa.musiccollision.SourceFilter
import com.davoa.musiccollision.YandexUi
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.data.TrackSource
import com.davoa.musiccollision.ui.components.EqualizerBars
import com.davoa.musiccollision.ui.components.SourceEmblem
import com.davoa.musiccollision.ui.components.pressable
import com.davoa.musiccollision.ui.components.rememberCover
import com.davoa.musiccollision.ui.screens.Tab
import com.davoa.musiccollision.ui.theme.Juke
import com.davoa.musiccollision.ui.theme.Modern
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

// ===========================================================================
// Shared helpers
// ===========================================================================

/** Dominant colour of a cover, darkened a bit so white text stays readable. */
@Composable
fun rememberAccentOf(coverPath: String?): Color {
    val cover = rememberCover(coverPath)
    val color by produceState<Color?>(null, cover) {
        value = cover?.let { bmp ->
            withContext(Dispatchers.Default) {
                runCatching {
                    val p = Palette.from(bmp.asAndroidBitmap()).maximumColorCount(16).generate()
                    val rgb = p.darkVibrantSwatch?.rgb ?: p.vibrantSwatch?.rgb ?: p.mutedSwatch?.rgb ?: p.dominantSwatch?.rgb
                    rgb?.let { if (Modern.skin.isLight) lerp(Color(it), Color.White, 0.45f) else lerp(Color(it), Color.Black, 0.25f) }
                }.getOrNull()
            }
        }
    }
    val animated by animateColorAsState(color ?: (if (Modern.skin.isLight) Color(0xFFD9D4F5) else Color(0xFF3A3A4A)), tween(800), label = "accent")
    return animated
}

@Composable
fun CoverArt(coverPath: String?, modifier: Modifier = Modifier, corner: Dp = 6.dp, iconSize: Dp = 22.dp) {
    val cover = rememberCover(coverPath)
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(Brush.linearGradient(listOf(Modern.SurfaceHigh, Color(0xFF3A3A3A)))),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(cover, label = "cover") { bmp ->
            if (bmp != null) {
                Image(bmp, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MusicNote, null, tint = Modern.TextFaint, modifier = Modifier.size(iconSize))
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

// ===========================================================================
// Scaffold: content + mini player + bottom navigation
// ===========================================================================

@Composable
fun ModernScaffold(
    tab: Tab,
    onTab: (Tab) -> Unit,
    playback: PlaybackUi,
    coverPath: String?,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    content: @Composable (Tab) -> Unit,
) {
    BackHandler(enabled = tab != Tab.SHELF) { onTab(Tab.SHELF) }
    // The player slides up as an overlay; the screens, mini player and bar underneath stay still.
    var lastTab by remember { mutableStateOf(Tab.SHELF) }
    if (tab != Tab.NOW) lastTab = tab

    Box(Modifier.fillMaxSize().background(Modern.Bg)) {
        SkinDecor(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = lastTab,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                modifier = Modifier.weight(1f),
                label = "modernTabs",
            ) { current -> Box(Modifier.fillMaxSize()) { content(current) } }

            AnimatedVisibility(
                visible = playback.track != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                ModernMiniPlayer(playback, coverPath, onOpen = { onTab(Tab.NOW) }, onToggle = onToggle, onNext = onNext)
            }
            ModernBottomBar(tab, onTab)
        }

        AnimatedVisibility(
            visible = tab == Tab.NOW,
            enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) { it },
            exit = slideOutVertically(tween(280)) { it },
        ) {
            Box(Modifier.fillMaxSize().background(Modern.Bg)) { content(Tab.NOW) }
        }
    }
}

@Composable
private fun ModernMiniPlayer(playback: PlaybackUi, coverPath: String?, onOpen: () -> Unit, onToggle: () -> Unit, onNext: () -> Unit) {
    val accent = rememberAccentOf(coverPath)
    val progress = if (playback.durationMs > 0) playback.positionMs.toFloat() / playback.durationMs else 0f
    val pull = remember { mutableFloatStateOf(0f) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accent)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { if (pull.floatValue < -50f) onOpen(); pull.floatValue = 0f },
                    onDragCancel = { pull.floatValue = 0f },
                ) { _, dy -> pull.floatValue += dy }
            }
            .pressable(onOpen),
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverArt(coverPath, Modifier.size(42.dp), corner = 4.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(playback.track?.title.orEmpty(), style = MaterialTheme.typography.titleSmall, color = Modern.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (playback.isBuffering) "Загрузка…" else playback.track?.performer.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Modern.Text.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(Modifier.size(40.dp).pressable(onToggle), contentAlignment = Alignment.Center) {
                Crossfade(playback.isPlaying, label = "miniPlay") {
                    Icon(if (it) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Modern.Text, modifier = Modifier.size(30.dp))
                }
            }
            Box(Modifier.size(40.dp).pressable(onNext), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.SkipNext, null, tint = Modern.Text, modifier = Modifier.size(28.dp))
            }
        }
        Box(Modifier.padding(horizontal = 8.dp).fillMaxWidth().height(2.dp).background(Color.White.copy(alpha = 0.25f), RoundedCornerShape(1.dp))) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().background(Color.White, RoundedCornerShape(1.dp)))
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun ModernBottomBar(tab: Tab, onTab: (Tab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Modern.Bg.copy(alpha = 0.92f), lerp(Modern.Bg, if (Modern.skin.isLight) Color.White else Color.Black, 0.7f))))
            .padding(top = 8.dp, bottom = 10.dp),
    ) {
        listOf(
            Triple(Tab.SHELF, Icons.Rounded.Home, "Музыка"),
            Triple(Tab.SEARCH, Icons.Rounded.Search, "Поиск"),
            Triple(Tab.NOW, Icons.Rounded.LibraryMusic, "Играет"),
            Triple(Tab.STATS, Icons.Rounded.Insights, "Итоги"),
            Triple(Tab.SETTINGS, Icons.Rounded.Settings, "Настройки"),
        ).forEach { (t, icon, label) ->
            val selected = t == tab
            val color by animateColorAsState(if (selected) Modern.Text else Modern.TextFaint, label = "navColor")
            val scale by animateFloatAsState(if (selected) 1.1f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "navScale")
            Column(Modifier.weight(1f).pressable({ onTab(t) }), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icon, null, tint = color, modifier = Modifier.size(26.dp).graphicsLayer { scaleX = scale; scaleY = scale })
                Spacer(Modifier.height(3.dp))
                Text(label, style = MaterialTheme.typography.labelSmall, color = color)
            }
        }
    }
}

// ===========================================================================
// Library
// ===========================================================================

@Composable
fun ModernShelf(
    tracks: List<Track>,
    totalCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    loading: Boolean,
    hasSource: Boolean,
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
    onRefresh: () -> Unit,
    onWave: () -> Unit = {},
    waveActive: Boolean = false,
    waveLoading: Boolean = false,
    likedKeys: Set<String> = emptySet(),
    onToggleLike: (Track) -> Unit = {},
    sort: com.davoa.musiccollision.SortMode = com.davoa.musiccollision.SortMode.DATE,
    onSort: (com.davoa.musiccollision.SortMode) -> Unit = {},
    onArtist: (Track) -> Unit = {},
    downloaded: Set<String> = emptySet(),
) {
    var actionsFor by remember { mutableStateOf<Track?>(null) }
    val headerColor = rememberAccentOf(playback.track?.let { covers[it.key] })

    Box(Modifier.fillMaxSize()) {
        // soft colour wash from the playing cover at the top
        Box(Modifier.fillMaxWidth().height(280.dp).background(Brush.verticalGradient(listOf(headerColor.copy(alpha = 0.55f), Modern.Bg))))

        PullToRefreshBox(isRefreshing = loading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                item(key = "title") {
                    Text(
                        "Моя музыка",
                        style = MaterialTheme.typography.displaySmall,
                        color = Modern.Text,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp),
                    )
                }
                if (totalCount == 0) {
                    item(key = "empty") {
                        if (loading) {
                            ModernSkeleton()
                        } else {
                            Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.LibraryMusic, null, tint = Modern.TextFaint, modifier = Modifier.size(64.dp))
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    if (hasSource) "Пока нет музыки" else "Подключи бота с музыкой или Яндекс Музыку",
                                    color = Modern.TextDim,
                                    textAlign = TextAlign.Center,
                                )
                                if (!hasSource) {
                                    Spacer(Modifier.height(16.dp))
                                    PillButton("Открыть настройки", onOpenSettings)
                                }
                            }
                        }
                    }
                    return@LazyColumn
                }
                if (hasYandex) {
                    item(key = "wave") { WaveCard(waveActive, waveLoading, onWave) }
                }
                item(key = "search") { SearchPill(query, onQueryChange) }
                item(key = "filters") {
                    val filters = SourceFilter.entries.filter { hasYandex || (it != SourceFilter.YANDEX && it != SourceFilter.TELEGRAM) }
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filters) { f ->
                            ModernChip(
                                when (f) {
                                    SourceFilter.ALL -> "Все"
                                    SourceFilter.FAVORITES -> "Избранное"
                                    SourceFilter.DOWNLOADED -> "Скачанные · ${downloaded.size}"
                                    SourceFilter.TELEGRAM -> "Telegram"
                                    SourceFilter.YANDEX -> "Яндекс"
                                },
                                selected = f == sourceFilter,
                            ) { onSourceFilter(f) }
                        }
                    }
                }
                item(key = "sort") {
                    Row(Modifier.padding(horizontal = 16.dp)) {
                        com.davoa.musiccollision.ui.features.SortButton(sort, onSort, Modern.Text, Modern.Accent, Modern.SurfaceHigh)
                    }
                }
                if (query.isBlank() && tracks.size > 4 && sort == com.davoa.musiccollision.SortMode.DATE) {
                    item(key = "recentTitle") {
                        Text("Недавно добавленные", style = MaterialTheme.typography.headlineSmall, color = Modern.Text, modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 10.dp))
                    }
                    item(key = "recentRow") {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(tracks.take(12), key = { "r" + it.key }) { t ->
                                Column(Modifier.width(140.dp).pressable({ onPlay(t) })) {
                                    Box {
                                        CoverArt(covers[t.key], Modifier.size(140.dp).shadow(8.dp, RoundedCornerShape(6.dp)), iconSize = 44.dp)
                                        SourceEmblem(t.source, 20.dp, Modifier.align(Alignment.BottomEnd).padding(6.dp))
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(t.title, style = MaterialTheme.typography.titleSmall, color = if (playback.track?.key == t.key) Modern.Accent else Modern.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(t.performer, style = MaterialTheme.typography.bodySmall, color = Modern.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    item(key = "allTitle") {
                        Text("Все треки · ${tracks.size}", style = MaterialTheme.typography.headlineSmall, color = Modern.Text, modifier = Modifier.padding(start = 16.dp, top = 22.dp, bottom = 6.dp))
                    }
                }
                if (tracks.isEmpty()) {
                    item(key = "nothing") {
                        Text(
                            when (sourceFilter) {
                                SourceFilter.FAVORITES -> "Добавь треки в избранное — они появятся здесь"
                                SourceFilter.DOWNLOADED -> "Пока ничего не скачано. Прослушанные треки сохраняются на телефоне и появятся здесь"
                                else -> "Ничего не нашлось"
                            },
                            color = Modern.TextDim,
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                itemsIndexed(tracks, key = { _, t -> t.key }) { _, track ->
                    val isCurrent = playback.track?.key == track.key
                    ModernTrackRow(
                        track = track,
                        coverPath = covers[track.key],
                        isCurrent = isCurrent,
                        isPlaying = isCurrent && playback.isPlaying,
                        isBuffering = isCurrent && playback.isBuffering,
                        isFavorite = track.key in favorites,
                        onClick = { onPlay(track) },
                        onMore = { actionsFor = track },
                        isLiked = track.key in likedKeys,
                        isOffline = track.key in downloaded,
                        onToggleFavorite = { onToggleFavorite(track) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }

    actionsFor?.let { track ->
        ModernActionsSheet(
            track = track,
            coverPath = covers[track.key],
            isFavorite = track.key in favorites,
            onDismiss = { actionsFor = null },
            onPlay = { onPlay(track); actionsFor = null },
            onPlayNext = { onPlayNext(track); actionsFor = null },
            onAddToQueue = { onAddToQueue(track); actionsFor = null },
            onToggleFavorite = { onToggleFavorite(track); actionsFor = null },
            isLiked = track.key in likedKeys,
            onToggleLike = { onToggleLike(track); actionsFor = null },
            onArtist = { onArtist(track); actionsFor = null },
        )
    }
}

/** «Моя волна» — big animated card. */
@Composable
private fun WaveCard(active: Boolean, loading: Boolean, onClick: () -> Unit) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "wave")
    val phase by t.animateFloat(0f, 6.283f, androidx.compose.animation.core.infiniteRepeatable(tween(3000, easing = androidx.compose.animation.core.LinearEasing)), label = "wavePhase")
    Box(
        Modifier
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Modern.Accent2, Modern.Accent)))
            .pressable(onClick),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            for (k in 0 until 3) {
                val path = androidx.compose.ui.graphics.Path()
                val amp = size.height * (0.10f + k * 0.05f)
                val base = size.height * (0.55f + k * 0.08f)
                path.moveTo(0f, base)
                var x = 0f
                while (x <= size.width) {
                    path.lineTo(x, base + amp * kotlin.math.sin(x / size.width * 6.283f * (1.2f + k * 0.4f) + phase * (1 + k * 0.3f)))
                    x += 8f
                }
                drawPath(path, Color.White.copy(alpha = 0.25f - k * 0.06f), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
            }
        }
        Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Моя волна", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Text(
                    if (active) "Играет · подбирается под тебя" else "Бесконечные рекомендации Яндекса",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            Box(Modifier.size(48.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = Color.Black, strokeWidth = 2.dp)
                else Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun SearchPill(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text("Что хочешь послушать?") },
        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = Color.Black) },
        trailingIcon = if (query.isNotEmpty()) {
            { Icon(Icons.Rounded.Close, null, tint = Color.Black, modifier = Modifier.pressable({ onQueryChange("") })) }
        } else null,
        singleLine = true,
        shape = RoundedCornerShape(8.dp),
        keyboardOptions = KeyboardOptions.Default,
        textStyle = MaterialTheme.typography.titleMedium,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = if (Modern.skin.isLight) Modern.SurfaceHigh else Color.White,
            unfocusedContainerColor = if (Modern.skin.isLight) Modern.SurfaceHigh else Color.White,
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedTextColor = Color.Black,
            unfocusedTextColor = Color.Black,
            cursorColor = Modern.AccentDark,
            focusedPlaceholderColor = Color(0xFF6A6A6A),
            unfocusedPlaceholderColor = Color(0xFF6A6A6A),
        ),
    )
}

@Composable
private fun ModernChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Modern.Accent else Modern.SurfaceHigh, label = "chipBg")
    val fg by animateColorAsState(if (selected) Modern.OnAccent else Modern.Text, label = "chipFg")
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = fg,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .pressable(onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit, filled: Boolean = true, modifier: Modifier = Modifier, loading: Boolean = false) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) Modern.Accent else Color.Transparent)
            .then(if (filled) Modifier else Modifier.border(1.dp, Modern.TextFaint, RoundedCornerShape(50)))
            .pressable(onClick, enabled = !loading)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = if (filled) Modern.OnAccent else Modern.Text, strokeWidth = 2.dp)
        } else {
            Text(text, style = MaterialTheme.typography.labelLarge, color = if (filled) Modern.OnAccent else Modern.Text)
        }
    }
}

@Composable
private fun ModernTrackRow(
    track: Track,
    coverPath: String?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    isLiked: Boolean = false,
    isOffline: Boolean = false,
    onToggleFavorite: () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onMore()
                },
            )
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CoverArt(coverPath, Modifier.size(52.dp), corner = 4.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    if (isBuffering) CircularProgressIndicator(Modifier.size(12.dp), color = Modern.Accent, strokeWidth = 2.dp)
                    else EqualizerBars(isPlaying, color = Modern.Accent, height = 12.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isCurrent) Modern.Accent else Modern.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isLiked) {
                    Icon(Icons.Rounded.Favorite, null, tint = Modern.Accent, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                }
                SourceEmblem(track.source, 13.dp)
                Spacer(Modifier.width(5.dp))
                if (isOffline) {
                    Icon(Icons.Rounded.DownloadDone, "Скачан", tint = Modern.Accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    listOfNotNull(track.performer.ifBlank { null }, track.durationText.takeIf { track.durationSec > 0 }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = Modern.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HeartButton(isFavorite, onToggleFavorite, Icons.Rounded.Star, Icons.Rounded.StarBorder, activeTint = Modern.Accent2, size = 22.dp)
        Box(Modifier.size(40.dp).pressable(onMore), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MoreVert, null, tint = Modern.TextDim)
        }
    }
}

@Composable
private fun ModernSkeleton() {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "sk")
    val a by t.animateFloat(0.3f, 0.7f, androidx.compose.animation.core.infiniteRepeatable(tween(700), androidx.compose.animation.core.RepeatMode.Reverse), label = "skA")
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(8) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(4.dp)).background(Modern.SurfaceHigh.copy(alpha = a)))
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.width(180.dp).height(12.dp).clip(RoundedCornerShape(3.dp)).background(Modern.SurfaceHigh.copy(alpha = a)))
                    Box(Modifier.width(110.dp).height(10.dp).clip(RoundedCornerShape(3.dp)).background(Modern.SurfaceHigh.copy(alpha = a * 0.8f)))
                }
            }
        }
    }
}

@Composable
private fun SheetRow(icon: ImageVector, text: String, tint: Color = Modern.Text, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).pressable(onClick).padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(18.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = Modern.Text)
    }
}

@Composable
private fun ModernSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Modern.Surface,
        contentColor = Modern.Text,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp), content = content)
    }
}

@Composable
private fun ModernActionsSheet(
    track: Track,
    coverPath: String?,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    isLiked: Boolean = false,
    onToggleLike: () -> Unit = {},
    onArtist: () -> Unit = {},
) {
    ModernSheet(onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverArt(coverPath, Modifier.size(56.dp), corner = 4.dp)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(track.title, style = MaterialTheme.typography.titleLarge, color = Modern.Text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(track.performer, style = MaterialTheme.typography.bodyMedium, color = Modern.TextDim, maxLines = 1)
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(Modern.Divider))
        Spacer(Modifier.height(4.dp))
        SheetRow(Icons.Rounded.PlayArrow, "Слушать", onClick = onPlay)
        if (track.performer.isNotBlank()) SheetRow(Icons.Rounded.Person, "Исполнитель: ${track.performer.split(",").first().trim()}", onClick = onArtist)
        @Suppress("DEPRECATION")
        SheetRow(Icons.Rounded.PlaylistPlay, "Играть следующим", onClick = onPlayNext)
        @Suppress("DEPRECATION")
        SheetRow(Icons.Rounded.PlaylistAdd, "Добавить в очередь", onClick = onAddToQueue)
        SheetRow(
            if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            if (isFavorite) "Убрать из избранного" else "В избранное",
            tint = if (isFavorite) Modern.Accent2 else Modern.Text,
            onClick = onToggleFavorite,
        )
        if (track.source == TrackSource.YANDEX) {
            SheetRow(
                if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (isLiked) "Убрать из «Мне нравится»" else "Добавить в «Мне нравится»",
                tint = if (isLiked) Modern.Accent else Modern.Text,
                onClick = onToggleLike,
            )
        }
    }
}

// ===========================================================================
// Now playing
// ===========================================================================

private enum class ModernSheetKind { QUEUE, SLEEP, INFO }

@Composable
fun ModernNowPlaying(
    playback: PlaybackUi,
    coverPath: String?,
    covers: Map<String, String>,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onQueueItem: (QueueEntry) -> Unit,
    onQueueRemove: (QueueEntry) -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onSkipBy: (Long) -> Unit,
    speed: Float,
    onSpeed: (Float) -> Unit,
    sleepTimer: SleepTimerUi,
    onSleepTimer: (Int?) -> Unit,
    onLyrics: () -> Unit = {},
    onEqualizer: () -> Unit = {},
    spectrum: FloatArray? = null,
    side: Char = 'A',
    onFlip: () -> Unit = {},
    isLiked: Boolean = false,
    onToggleLike: () -> Unit = {},
    onArtist: (Track) -> Unit = {},
) {
    val accent = rememberAccentOf(coverPath)
    var sheet by remember { mutableStateOf<ModernSheetKind?>(null) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    val progress = if (playback.durationMs > 0) playback.positionMs.toFloat() / playback.durationMs else 0f
    val pullDown = remember { mutableFloatStateOf(0f) }

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(accent, lerp(accent, Modern.Bg, 0.6f), Modern.Bg))),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
        ) {
            // top bar
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = { if (pullDown.floatValue > 100f) onClose(); pullDown.floatValue = 0f },
                            onDragCancel = { pullDown.floatValue = 0f },
                        ) { _, dy -> pullDown.floatValue += dy }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(40.dp).pressable(onClose), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.KeyboardArrowDown, null, tint = Modern.Text, modifier = Modifier.size(32.dp))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ИГРАЕТ ИЗ", style = MaterialTheme.typography.labelSmall, color = Modern.Text.copy(alpha = 0.7f))
                    Text(
                        when (playback.track?.source) {
                            TrackSource.YANDEX -> "Яндекс Музыка · Мне нравится"
                            TrackSource.TELEGRAM -> "Telegram · чат с ботом"
                            null -> "Music Collision"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = Modern.Text,
                    )
                }
                Box(Modifier.size(40.dp).pressable({ sheet = ModernSheetKind.QUEUE }), contentAlignment = Alignment.Center) {
                    @Suppress("DEPRECATION")
                    Icon(Icons.Rounded.QueueMusic, null, tint = Modern.Text)
                }
            }

            Spacer(Modifier.height(28.dp))
            if (Modern.skin.art == com.davoa.musiccollision.ui.theme.ArtStyle.CASSETTE) {
                CassetteDeck(
                    track = playback.track,
                    coverPath = coverPath,
                    playing = playback.isPlaying,
                    progress = progress,
                    positionMs = playback.positionMs,
                    spectrum = spectrum,
                    onToggle = onToggle,
                    onPlay = { if (!playback.isPlaying) onToggle() },
                    onPause = { if (playback.isPlaying) onToggle() },
                    onNext = onNext,
                    onPrevious = onPrevious,
                    side = side,
                    onFlip = onFlip,
                )
            } else {
                SwipeableArtwork(coverPath, playback.isPlaying, onToggle, onNext, onPrevious, playback.track, progress)
            }
            AnimatedVisibility(spectrum != null && Modern.skin.art != com.davoa.musiccollision.ui.theme.ArtStyle.CASSETTE) {
                com.davoa.musiccollision.ui.features.SpectrumBars(
                    spectrum ?: FloatArray(0),
                    listOf(Modern.Accent, Modern.Accent2),
                    Modifier.fillMaxWidth().height(44.dp).padding(top = 12.dp),
                    mirrored = true,
                )
            }
            Spacer(Modifier.height(24.dp))

            // title + favourite
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(
                    targetState = playback.track,
                    transitionSpec = { (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut()) },
                    contentKey = { it?.key },
                    modifier = Modifier.weight(1f),
                    label = "modernTitle",
                ) { track ->
                    Column(Modifier.pressable({ sheet = ModernSheetKind.INFO })) {
                        Text(
                            track?.title ?: "Ничего не играет",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Modern.Text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (track != null) {
                                SourceEmblem(track.source, 15.dp)
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                track?.performer.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = Modern.TextDim,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.pressable({ track?.let(onArtist) }),
                            )
                        }
                    }
                }
                // ★ = favourites in the app, ♥ = «Мне нравится» in Yandex (Yandex tracks only)
                HeartButton(isFavorite, onToggleFavorite, Icons.Rounded.Star, Icons.Rounded.StarBorder, activeTint = Modern.Accent2)
                if (playback.track?.source == TrackSource.YANDEX) {
                    HeartButton(isLiked, onToggleLike)
                }
            }

            Spacer(Modifier.height(18.dp))
            ThinSeekBar(progress.coerceIn(0f, 1f), onDrag = { dragging = it }, onSeek = onSeek)
            Row(Modifier.fillMaxWidth()) {
                val shown = dragging?.let { (it * playback.durationMs).toLong() } ?: playback.positionMs
                Text(formatMs(shown), style = MaterialTheme.typography.labelSmall, color = Modern.TextDim)
                Spacer(Modifier.weight(1f))
                Text("-" + formatMs(playback.durationMs - shown), style = MaterialTheme.typography.labelSmall, color = Modern.TextDim)
            }

            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                ToggleDot(Icons.Rounded.Shuffle, playback.shuffle, onShuffle)
                Box(Modifier.size(52.dp).pressable(onPrevious), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipPrevious, null, tint = Modern.Text, modifier = Modifier.size(40.dp))
                }
                Box(
                    Modifier.size(70.dp).shadow(12.dp, CircleShape, ambientColor = Modern.Accent, spotColor = Modern.Accent).background(if (Modern.skin.art == com.davoa.musiccollision.ui.theme.ArtStyle.COVER) Modern.Text else Modern.Accent, CircleShape).pressable(onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    Crossfade(playback.isPlaying, label = "bigPlay") {
                        if (playback.isBuffering) CircularProgressIndicator(Modifier.size(28.dp), color = Modern.Bg, strokeWidth = 3.dp)
                        else Icon(if (it) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = if (Modern.skin.art == com.davoa.musiccollision.ui.theme.ArtStyle.COVER) Modern.Bg else Modern.OnAccent, modifier = Modifier.size(40.dp))
                    }
                }
                Box(Modifier.size(52.dp).pressable(onNext), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.SkipNext, null, tint = Modern.Text, modifier = Modifier.size(40.dp))
                }
                ToggleDot(if (playback.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, playback.repeat != RepeatMode.OFF, onRepeat)
            }

            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SmallAction(Icons.Rounded.Replay10, null) { onSkipBy(-10_000) }
                SmallAction(Icons.Rounded.Lyrics, null) { onLyrics() }
                SmallAction(Icons.Rounded.Equalizer, null) { onEqualizer() }
                SmallAction(Icons.Rounded.Bedtime, sleepText(sleepTimer), active = sleepTimer.active) { sheet = ModernSheetKind.SLEEP }
                SmallAction(Icons.Rounded.Speed, if (speed != 1f) speedText(speed) else null, active = speed != 1f) { onSpeed(nextSpeedOf(speed)) }
                SmallAction(Icons.Rounded.Forward10, null) { onSkipBy(10_000) }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    when (sheet) {
        ModernSheetKind.QUEUE -> ModernSheet({ sheet = null }) {
            Text("Далее", style = MaterialTheme.typography.titleLarge, color = Modern.Text)
            Spacer(Modifier.height(8.dp))
            if (playback.upNext.isEmpty()) Text("Очередь пуста", color = Modern.TextDim, modifier = Modifier.padding(vertical = 20.dp))
            LazyColumn(Modifier.height(420.dp)) {
                items(playback.upNext, key = { "${it.index}:${it.track.key}" }) { entry ->
                    Row(
                        Modifier.animateItem().fillMaxWidth().pressable({ onQueueItem(entry) }).padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CoverArt(covers[entry.track.key], Modifier.size(44.dp), corner = 4.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(entry.track.title, style = MaterialTheme.typography.titleSmall, color = Modern.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(entry.track.performer, style = MaterialTheme.typography.bodySmall, color = Modern.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(Modifier.size(36.dp).pressable({ onQueueRemove(entry) }), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Close, null, tint = Modern.TextFaint, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
        ModernSheetKind.SLEEP -> ModernSheet({ sheet = null }) {
            Text("Таймер сна", style = MaterialTheme.typography.titleLarge, color = Modern.Text)
            Text("Музыка плавно затихнет", style = MaterialTheme.typography.bodySmall, color = Modern.TextDim)
            Spacer(Modifier.height(8.dp))
            listOf(15, 30, 45, 60, 90).forEach { m ->
                SheetRow(Icons.Rounded.Bedtime, "$m минут") { onSleepTimer(m); sheet = null }
            }
            SheetRow(Icons.Rounded.MusicNote, "До конца трека") { onSleepTimer(0); sheet = null }
            if (sleepTimer.active) SheetRow(Icons.Rounded.Close, "Выключить таймер", tint = Modern.Accent) { onSleepTimer(null); sheet = null }
        }
        ModernSheetKind.INFO -> ModernSheet({ sheet = null }) {
            val track = playback.track
            val context = LocalContext.current
            val uri = LocalUriHandler.current
            if (track == null) {
                Text("Ничего не играет", color = Modern.TextDim)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CoverArt(coverPath, Modifier.size(64.dp), corner = 6.dp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(track.title, style = MaterialTheme.typography.titleLarge, color = Modern.Text)
                        Text(track.performer, style = MaterialTheme.typography.bodyMedium, color = Modern.TextDim)
                    }
                }
                Spacer(Modifier.height(14.dp))
                InfoLine("Длительность", formatMs(if (playback.durationMs > 0) playback.durationMs else track.durationSec * 1000L))
                InfoLine("Источник", if (track.source == TrackSource.TELEGRAM) "Telegram" else "Яндекс Музыка")
                if (track.sizeBytes > 0) InfoLine("Размер", "%.1f МБ".format(track.sizeBytes / 1_048_576.0))
                InfoLine("На телефоне", if (track.localPath != null) "сохранён" else "нет")
                Spacer(Modifier.height(8.dp))
                SheetRow(Icons.Rounded.Share, "Поделиться") {
                    val base = listOf(track.performer, track.title).filter { it.isNotBlank() }.joinToString(" — ")
                    val text = if (track.source == TrackSource.YANDEX) "$base\nhttps://music.yandex.ru/track/${track.remoteId}" else base
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Поделиться"))
                }
                if (track.source == TrackSource.YANDEX) {
                    SheetRow(Icons.Rounded.MusicNote, "Открыть в Яндекс Музыке") { uri.openUri("https://music.yandex.ru/track/${track.remoteId}") }
                }
            }
        }
        null -> Unit
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Modern.TextDim, modifier = Modifier.width(130.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Modern.Text)
    }
}

private fun sleepText(t: SleepTimerUi): String? {
    val endsAt = t.endsAtMs
    return when {
        t.endOfTrack -> "трек"
        endsAt != null -> "${((endsAt - System.currentTimeMillis()) / 60_000).coerceAtLeast(0) + 1} мин"
        else -> null
    }
}

private fun speedText(s: Float) = when {
    s < 0.9f -> "0.75×"
    s < 1.1f -> "1×"
    s < 1.4f -> "1.25×"
    else -> "1.5×"
}

private fun nextSpeedOf(s: Float) = when {
    s < 0.9f -> 1f
    s < 1.1f -> 1.25f
    s < 1.4f -> 1.5f
    else -> 0.75f
}

/** Big cover: shrinks a little on pause, follows the finger and flies away on swipe. */
@Composable
private fun SwipeableArtwork(
    coverPath: String?,
    playing: Boolean,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    track: Track? = null,
    progress: Float = 0f,
) {
    val scope = rememberCoroutineScope()
    val swipe = remember { Animatable(0f) }
    var switching by remember { mutableStateOf(false) }
    val toggle by rememberUpdatedState(onToggle)
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    val pauseScale by animateFloatAsState(if (playing) 1f else 0.86f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), label = "artScale")

    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f), contentAlignment = Alignment.Center) {
        val widthPx = constraints.maxWidth.toFloat()
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val f = (abs(swipe.value) / widthPx).coerceIn(0f, 1f)
                    translationX = swipe.value
                    rotationZ = swipe.value / widthPx * 8f
                    scaleX = pauseScale * (1f - f * 0.1f)
                    scaleY = pauseScale * (1f - f * 0.1f)
                    alpha = 1f - f * 0.6f
                }
                .shadow(
                    if (Modern.skin.art == com.davoa.musiccollision.ui.theme.ArtStyle.CASSETTE) 0.dp else if (playing) 28.dp else 12.dp,
                    RoundedCornerShape(10.dp),
                )
                .pointerInput(Unit) { detectTapGestures(onTap = { if (!switching) toggle() }) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val v = swipe.value
                                if (abs(v) > widthPx * 0.25f) {
                                    switching = true
                                    val dir = if (v < 0) -1f else 1f
                                    swipe.animateTo(dir * widthPx * 1.3f, tween(180, easing = FastOutLinearInEasing))
                                    if (dir < 0) next() else previous()
                                    swipe.snapTo(-dir * widthPx * 1.3f)
                                    swipe.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow))
                                    switching = false
                                } else {
                                    swipe.animateTo(0f, spring(dampingRatio = 0.55f))
                                }
                            }
                        },
                        onDragCancel = { scope.launch { swipe.animateTo(0f) } },
                    ) { change, d ->
                        change.consume()
                        if (!switching) scope.launch { swipe.snapTo(swipe.value + d) }
                    }
                },
        ) {
            when (Modern.skin.art) {
                com.davoa.musiccollision.ui.theme.ArtStyle.COVER -> CoverArt(coverPath, Modifier.fillMaxSize(), corner = 10.dp, iconSize = 96.dp)
                com.davoa.musiccollision.ui.theme.ArtStyle.CYBER -> CyberArt(coverPath, playing, Modifier.fillMaxSize())
                com.davoa.musiccollision.ui.theme.ArtStyle.CASSETTE -> CassetteArt(track, coverPath, playing, progress, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun HeartButton(
    active: Boolean,
    onToggle: () -> Unit,
    on: ImageVector = Icons.Rounded.Favorite,
    off: ImageVector = Icons.Rounded.FavoriteBorder,
    activeTint: Color = Modern.Accent,
    size: Dp = 28.dp,
) {
    val scale = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(active) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        scale.snapTo(0.5f)
        scale.animateTo(1f, spring(dampingRatio = 0.3f, stiffness = 500f))
    }
    val tint by animateColorAsState(if (active) activeTint else Modern.Text, label = "heart")
    Box(Modifier.size(size + 14.dp).pressable(onToggle), contentAlignment = Alignment.Center) {
        Icon(
            if (active) on else off,
            null,
            tint = tint,
            modifier = Modifier.size(size).graphicsLayer { scaleX = scale.value; scaleY = scale.value },
        )
    }
}

@Composable
private fun ToggleDot(icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    val tint by animateColorAsState(if (active) Modern.Accent else Modern.Text.copy(alpha = 0.75f), label = "toggleDot")
    Column(Modifier.size(48.dp).pressable(onClick), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
        AnimatedVisibility(active, enter = scaleIn() + fadeIn(), exit = fadeOut()) {
            Box(Modifier.padding(top = 3.dp).size(4.dp).background(Modern.Accent, CircleShape))
        }
    }
}

@Composable
private fun SmallAction(icon: ImageVector, badge: String?, active: Boolean = false, onClick: () -> Unit) {
    val tint by animateColorAsState(if (active) Modern.Accent else Modern.Text.copy(alpha = 0.75f), label = "smallAction")
    Column(Modifier.width(48.dp).pressable(onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        AnimatedVisibility(badge != null) {
            Text(badge.orEmpty(), style = MaterialTheme.typography.labelSmall, color = Modern.Accent, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Thin white progress line that thickens while dragging. */
@Composable
private fun ThinSeekBar(progress: Float, onDrag: (Float?) -> Unit, onSeek: (Float) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val seek by rememberUpdatedState(onSeek)
    val dragCb by rememberUpdatedState(onDrag)
    val thick by animateFloatAsState(if (drag != null) 1f else 0f, label = "thick")
    val shown = drag ?: progress
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(Unit) { detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { drag = (it.x / size.width).coerceIn(0f, 1f); dragCb(drag) },
                    onDragEnd = { drag?.let(seek); drag = null; dragCb(null) },
                    onDragCancel = { drag = null; dragCb(null) },
                ) { change, _ ->
                    change.consume()
                    drag = (change.position.x / size.width).coerceIn(0f, 1f)
                    dragCb(drag)
                }
            },
    ) {
        val h = (4.dp.toPx() + 3.dp.toPx() * thick)
        val cy = size.height / 2
        val fg = if (Modern.skin.art == com.davoa.musiccollision.ui.theme.ArtStyle.COVER) Modern.Text else Modern.Accent
        drawRoundRect(Modern.Text.copy(alpha = 0.22f), Offset(0f, cy - h / 2), Size(size.width, h), CornerRadius(h / 2))
        drawRoundRect(if (drag != null) Modern.Accent else fg, Offset(0f, cy - h / 2), Size(size.width * shown, h), CornerRadius(h / 2))
        drawCircle(fg, 6.dp.toPx() + 3.dp.toPx() * thick, Offset(size.width * shown, cy))
    }
}

// ===========================================================================
// Settings
// ===========================================================================

@Composable
fun ModernSettings(
    theme: AppTheme,
    onTheme: (AppTheme) -> Unit,
    botUsername: String,
    onBotUsernameChange: (String) -> Unit,
    onReload: () -> Unit,
    loading: Boolean,
    account: AccountUi?,
    cacheSize: Long?,
    busy: Boolean,
    onRefreshCache: () -> Unit,
    onClearCache: () -> Unit,
    onResetKeys: () -> Unit,
    onLogOut: () -> Unit,
    yandex: YandexUi,
    onYandexLogin: () -> Unit,
    onYandexCancel: () -> Unit,
    onYandexReload: () -> Unit,
    onYandexLogout: () -> Unit,
    sound: @Composable () -> Unit = {},
    backup: @Composable () -> Unit = {},
) {
    LaunchedEffect(Unit) { onRefreshCache() }
    val uri = LocalUriHandler.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Настройки", style = MaterialTheme.typography.displaySmall, color = Modern.Text, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))

        Section("Оформление") {
            ThemePicker(theme, onTheme, modern = true)
        }

        Section("Звук") { sound() }

        Section("Бот с музыкой") {
            OutlinedTextField(
                value = botUsername,
                onValueChange = onBotUsernameChange,
                label = { Text("Username бота") },
                placeholder = { Text("@music_bot") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Modern.Accent,
                    focusedLabelColor = Modern.Accent,
                    cursorColor = Modern.Accent,
                    unfocusedBorderColor = Modern.Divider,
                ),
            )
            PillButton("Обновить музыку", onReload, loading = loading, modifier = Modifier.fillMaxWidth())
        }

        Section("Яндекс Музыка") {
            when {
                yandex.userCode != null -> {
                    Text("Скопируй код, открой страницу, войди и введи его:", color = Modern.TextDim, style = MaterialTheme.typography.bodySmall)
                    Text(
                        yandex.userCode,
                        style = MaterialTheme.typography.displaySmall,
                        color = Modern.Accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    PillButton("Открыть ya.ru/device", {
                        clipboard.setText(androidx.compose.ui.text.AnnotatedString(yandex.userCode))
                        uri.openUri(yandex.verificationUrl ?: "https://ya.ru/device")
                    }, modifier = Modifier.fillMaxWidth())
                    PillButton("Отмена", onYandexCancel, filled = false, modifier = Modifier.fillMaxWidth())
                }
                yandex.connected -> {
                    Text(if (yandex.loading) "Загружаем «Мне нравится»…" else "Подключено · треков: ${yandex.trackCount}", color = Modern.Text)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PillButton("Обновить", onYandexReload, loading = yandex.loading, modifier = Modifier.weight(1f))
                        PillButton("Выйти", onYandexLogout, filled = false, modifier = Modifier.weight(1f))
                    }
                }
                else -> {
                    Text("Добавь треки из «Мне нравится». Нужна подписка Плюс.", color = Modern.TextDim, style = MaterialTheme.typography.bodySmall)
                    PillButton("Войти через Яндекс", onYandexLogin, loading = yandex.loading, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Section("Резервная копия") { backup() }

        Section("Аккаунт Telegram") {
            Text(account?.name?.ifBlank { null } ?: "—", style = MaterialTheme.typography.titleMedium, color = Modern.Text)
            if (!account?.phone.isNullOrBlank()) Text(account!!.phone, color = Modern.TextDim, style = MaterialTheme.typography.bodySmall)
            PillButton("Выйти из Telegram", onLogOut, filled = false, loading = busy, modifier = Modifier.fillMaxWidth())
        }

        Section("Хранилище") {
            Text(cacheSize?.let { formatBytesM(it) } ?: "считаем…", style = MaterialTheme.typography.titleMedium, color = Modern.Text)
            Text("Прослушанные треки сохраняются и играют без интернета", color = Modern.TextDim, style = MaterialTheme.typography.bodySmall)
            PillButton("Очистить", onClearCache, filled = false, loading = busy, modifier = Modifier.fillMaxWidth())
        }

        Section("Ключи my.telegram.org") {
            PillButton("Изменить api_id / api_hash", onResetKeys, filled = false, modifier = Modifier.fillMaxWidth())
        }

        Text("Music Collision ${BuildConfig.VERSION_NAME}", color = Modern.TextFaint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp))
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Modern.Surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = Modern.Text)
        content()
    }
}

private fun formatBytesM(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1f ГБ".format(bytes / (1L shl 30).toDouble())
    bytes >= 1L shl 20 -> "%.0f МБ".format(bytes / (1L shl 20).toDouble())
    else -> "%.0f КБ".format(bytes / 1024.0)
}

// ===========================================================================
// Theme picker (used in both themes' settings)
// ===========================================================================

@Composable
fun ThemePicker(current: AppTheme, onPick: (AppTheme) -> Unit, modern: Boolean) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(AppTheme.entries.toList()) { theme ->
            val selected = theme == current
            val ring by animateColorAsState(
                if (selected) (if (modern) Modern.Accent else Juke.NeonCyan) else Color.Gray.copy(alpha = 0.3f),
                label = "themeRing",
            )
            val lift by animateFloatAsState(if (selected) 1f else 0.94f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "themeLift")
            Column(
                Modifier.width(96.dp).graphicsLayer { scaleX = lift; scaleY = lift }.pressable({ onPick(theme) }),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.6f)
                        .clip(RoundedCornerShape(12.dp))
                        .border(if (selected) 3.dp else 1.dp, ring, RoundedCornerShape(12.dp)),
                ) {
                    ThemePreview(theme)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    theme.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) ring else (if (modern) Modern.TextDim else Juke.Mist),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

/** Tiny drawn preview of each theme. */
@Composable
private fun ThemePreview(theme: AppTheme) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (theme) {
            AppTheme.JUKEBOX -> {
                drawRect(Brush.verticalGradient(listOf(Juke.NightRaised, Juke.Night)))
                // arch window with neon
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(w * 0.15f, h * 0.55f)
                    lineTo(w * 0.15f, h * 0.25f)
                    arcTo(androidx.compose.ui.geometry.Rect(w * 0.15f, h * 0.08f, w * 0.85f, h * 0.42f), 180f, 180f, false)
                    lineTo(w * 0.85f, h * 0.55f)
                    close()
                }
                drawPath(p, Juke.NightPanel)
                drawPath(p, Juke.NeonPink, style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
                drawCircle(Juke.Vinyl, w * 0.22f, Offset(w / 2, h * 0.33f))
                drawCircle(Juke.Cherry, w * 0.07f, Offset(w / 2, h * 0.33f))
                // title strip
                drawRoundRect(Juke.Cream, Offset(w * 0.1f, h * 0.62f), Size(w * 0.8f, h * 0.09f), CornerRadius(4f))
                drawRect(Juke.Cherry, Offset(w * 0.1f, h * 0.63f), Size(w * 0.8f, 2f))
                drawCircle(Juke.NeonRed, w * 0.1f, Offset(w / 2, h * 0.83f))
                // bubble tubes
                drawRect(Juke.NeonCyan.copy(alpha = 0.7f), Offset(0f, 0f), Size(w * 0.04f, h))
                drawRect(Juke.NeonCyan.copy(alpha = 0.7f), Offset(w * 0.96f, 0f), Size(w * 0.04f, h))
            }
            AppTheme.CYBER -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF1E1238), Color(0xFF0A0614))))
                for (i in 0..6) {
                    val y = h * (0.75f + i * i * 0.006f)
                    drawLine(Color(0xFFFF2A6D).copy(alpha = 0.6f), Offset(0f, y), Offset(w, y), 1.5f)
                }
                for (i in -4..4) drawLine(Color(0xFFFF2A6D).copy(alpha = 0.5f), Offset(w / 2 + i * w * 0.06f, h * 0.75f), Offset(w / 2 + i * w * 0.3f, h), 1.5f)
                drawRoundRect(Color(0xFF00F0FF), Offset(w * 0.15f, h * 0.12f), Size(w * 0.7f, w * 0.7f), CornerRadius(6f), style = androidx.compose.ui.graphics.drawscope.Stroke(3f))
                drawRoundRect(Color(0xFFFF2A6D).copy(alpha = 0.5f), Offset(w * 0.18f, h * 0.14f), Size(w * 0.64f, w * 0.64f), CornerRadius(4f))
                drawCircle(Color(0xFF00F0FF), w * 0.09f, Offset(w / 2, h * 0.66f))
            }
            AppTheme.CASSETTE -> {
                drawRect(Color(0xFF1F1A17))
                listOf(Color(0xFFFFC300), Color(0xFFFF8A00), Color(0xFFE63946), Color(0xFF2A9D8F)).forEachIndexed { i, c ->
                    drawRect(c, Offset(0f, h * (0.06f + i * 0.035f)), Size(w, h * 0.03f))
                }
                drawRoundRect(Color(0xFF2B2420), Offset(w * 0.08f, h * 0.3f), Size(w * 0.84f, h * 0.3f), CornerRadius(8f))
                drawRoundRect(Color(0xFFF4E9D8), Offset(w * 0.14f, h * 0.33f), Size(w * 0.72f, h * 0.12f), CornerRadius(4f))
                drawCircle(Color(0xFF8A7764), w * 0.08f, Offset(w * 0.33f, h * 0.52f))
                drawCircle(Color(0xFF8A7764), w * 0.08f, Offset(w * 0.67f, h * 0.52f))
                drawCircle(Color(0xFFFF8A00), w * 0.09f, Offset(w / 2, h * 0.8f))
            }
            AppTheme.LIGHT -> {
                drawRect(Color(0xFFF6F6F9))
                drawRoundRect(Color(0xFFB9A8FF), Offset(w * 0.12f, h * 0.1f), Size(w * 0.76f, w * 0.76f), CornerRadius(8f))
                drawRoundRect(Color(0xFF111114), Offset(w * 0.12f, h * 0.6f), Size(w * 0.5f, h * 0.03f), CornerRadius(4f))
                drawRoundRect(Color(0xFF9A9AA5), Offset(w * 0.12f, h * 0.65f), Size(w * 0.3f, h * 0.025f), CornerRadius(4f))
                drawRoundRect(Color(0xFFE0E0E8), Offset(w * 0.12f, h * 0.72f), Size(w * 0.76f, 4f), CornerRadius(2f))
                drawRoundRect(Color(0xFF6C4DFF), Offset(w * 0.12f, h * 0.72f), Size(w * 0.35f, 4f), CornerRadius(2f))
                drawCircle(Color(0xFF111114), w * 0.1f, Offset(w / 2, h * 0.84f))
            }
            AppTheme.MODERN -> {
                drawRect(Brush.verticalGradient(listOf(Color(0xFF6B2D5C), Color(0xFF1A1A1A), Color(0xFF0A0A0A))))
                drawRoundRect(Color(0xFFE8A87C), Offset(w * 0.12f, h * 0.1f), Size(w * 0.76f, w * 0.76f), CornerRadius(8f))
                drawRoundRect(Color.White, Offset(w * 0.12f, h * 0.6f), Size(w * 0.5f, h * 0.03f), CornerRadius(4f))
                drawRoundRect(Color.White.copy(alpha = 0.5f), Offset(w * 0.12f, h * 0.65f), Size(w * 0.3f, h * 0.025f), CornerRadius(4f))
                drawRoundRect(Color.White.copy(alpha = 0.3f), Offset(w * 0.12f, h * 0.72f), Size(w * 0.76f, 4f), CornerRadius(2f))
                drawRoundRect(Color.White, Offset(w * 0.12f, h * 0.72f), Size(w * 0.35f, 4f), CornerRadius(2f))
                drawCircle(Color.White, w * 0.1f, Offset(w / 2, h * 0.84f))
                drawCircle(Modern.Accent, w * 0.025f, Offset(w * 0.85f, h * 0.84f))
            }
        }
    }
}
