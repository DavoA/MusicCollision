@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package com.davoa.musiccollision.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import android.os.Build
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import com.davoa.musiccollision.ui.components.JukeIcon
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.palette.graphics.Palette
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.QueueEntry
import com.davoa.musiccollision.RepeatMode
import com.davoa.musiccollision.SleepTimerUi
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.data.TrackSource
import com.davoa.musiccollision.ui.components.ButtonStyle
import com.davoa.musiccollision.ui.components.JukeButton
import com.davoa.musiccollision.ui.components.JukeboxDeck
import com.davoa.musiccollision.ui.components.TitleStrip
import com.davoa.musiccollision.ui.components.chromeFrame
import com.davoa.musiccollision.ui.components.glow
import com.davoa.musiccollision.ui.components.rememberNeonColor
import com.davoa.musiccollision.ui.components.PlayerIcon
import com.davoa.musiccollision.ui.components.PlayerIconView
import com.davoa.musiccollision.ui.components.SourceEmblem
import com.davoa.musiccollision.ui.components.VinylRecord
import com.davoa.musiccollision.ui.components.pressable
import com.davoa.musiccollision.ui.components.rememberCover
import com.davoa.musiccollision.ui.theme.Juke
import com.davoa.musiccollision.ui.theme.BadgeFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class Sheet { QUEUE, SLEEP, INFO }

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
    isLiked: Boolean = false,
    onToggleLike: () -> Unit = {},
    onArtist: (com.davoa.musiccollision.data.Track) -> Unit = {},
) {
    var sheet by remember { mutableStateOf<Sheet?>(null) }
    var dragging by remember { mutableStateOf<Float?>(null) }
    var showRemaining by remember { mutableStateOf(false) }
    val pullDown = remember { mutableFloatStateOf(0f) }
    val progress = if (playback.durationMs > 0) playback.positionMs.toFloat() / playback.durationMs else 0f

    // Background glow takes the main colour of the cover
    val cover = rememberCover(coverPath)
    val accent = rememberCoverAccent(cover)
    val neon by rememberNeonColor()
    val glowColor by animateColorAsState(accent ?: Juke.NeonPink, tween(900), label = "glow")

    Box(Modifier.fillMaxSize()) {
        // Blurred cover as a backdrop (real blur on Android 12+, soft fade on older phones)
        Crossfade(cover, animationSpec = tween(700), label = "backdrop") { bmp ->
            if (bmp != null) {
                Image(
                    bmp, null,
                    Modifier.fillMaxSize().blur(70.dp).graphicsLayer { alpha = if (Build.VERSION.SDK_INT >= 31) 0.55f else 0.18f },
                    contentScale = ContentScale.Crop,
                )
            }
        }
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Juke.Night.copy(alpha = 0.35f), Juke.Night.copy(alpha = 0.75f), Juke.Night))))
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    listOf(glowColor.copy(alpha = 0.4f), glowColor.copy(alpha = 0.1f), Color.Transparent),
                    center = Offset(size.width / 2, size.height * 0.32f),
                    radius = size.width * 0.95f,
                ),
            )
        }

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
                    .padding(top = 8.dp, bottom = 4.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (pullDown.floatValue > 120f) onClose()
                                pullDown.floatValue = 0f
                            },
                            onDragCancel = { pullDown.floatValue = 0f },
                        ) { _, dy -> pullDown.floatValue += dy }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIcon(onClose) { JukeIcon(Icons.Rounded.KeyboardArrowDown, Juke.Chrome, 28.dp) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "Сейчас играет",
                        style = MaterialTheme.typography.headlineSmall.copy(shadow = glow(Juke.NeonAmber, 18f)),
                        color = Juke.NeonAmber,
                    )
                    AnimatedContent(
                        targetState = if (playback.isBuffering) "опускаем иглу…" else rpmLabel(speed),
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "sub",
                    ) {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = Juke.Mist)
                    }
                }
                RoundIcon({ sheet = Sheet.QUEUE }) { PlayerIconView(PlayerIcon.QUEUE, Juke.Chrome, 22.dp) }
            }

            Spacer(Modifier.height(6.dp))
            JukeboxDeck(
                playing = playback.isPlaying,
                buffering = playback.isBuffering,
                progress = progress,
                coverPath = coverPath,
                onTogglePlay = onToggle,
                onNext = onNext,
                onPrevious = onPrevious,
                spectrum = spectrum,
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Spacer(Modifier.height(14.dp))

            // Title — slides when the track changes; long titles scroll
            AnimatedContent(
                targetState = playback.track,
                transitionSpec = {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 3 } + fadeOut())
                },
                contentKey = { it?.key },
                label = "title",
            ) { track ->
                Box(Modifier.pressable({ sheet = Sheet.INFO })) {
                TitleStrip(Modifier.fillMaxWidth().padding(end = 0.dp)) {
                    Text(
                        track?.title ?: "Выбери пластинку",
                        style = MaterialTheme.typography.titleLarge,
                        color = Juke.Ink,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 34.dp).basicMarquee(),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        if (track != null) {
                            SourceEmblem(track.source, 16.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            track?.performer?.ifBlank { null } ?: "Music Collision",
                            style = MaterialTheme.typography.titleMedium,
                            color = Juke.Cherry,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.pressable({ track?.let(onArtist) }),
                        )
                    }
                }
                if (track != null) {
                    FavoriteButton(isFavorite, onToggleFavorite, Modifier.align(Alignment.CenterEnd).padding(end = 10.dp))
                    if (track.source == com.davoa.musiccollision.data.TrackSource.YANDEX) {
                        // ♥ = «Мне нравится» in Yandex
                        Icon(
                            if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Мне нравится",
                            tint = if (isLiked) Juke.Cherry else Juke.InkSoft,
                            modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp).size(28.dp).pressable(onToggleLike),
                        )
                    }
                }
                }
            }

            Spacer(Modifier.height(8.dp))
            NeonSeekBar(
                progress = progress.coerceIn(0f, 1f),
                color = neon,
                onDrag = { dragging = it },
                onSeek = onSeek,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val shown = dragging?.let { (it * playback.durationMs).toLong() } ?: playback.positionMs
                val timeStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = BadgeFont)
                Text(formatMs(shown), style = timeStyle, color = Juke.Mist)
                Text(
                    if (showRemaining) "-" + formatMs(playback.durationMs - shown) else formatMs(playback.durationMs),
                    style = timeStyle,
                    color = Juke.Mist,
                    modifier = Modifier.pointerInput(Unit) { detectTapGestures { showRemaining = !showRemaining } },
                )
            }

            Spacer(Modifier.height(6.dp))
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

            Spacer(Modifier.height(18.dp))
            // Secondary tools: small glass buttons, a badge shows only what is switched on
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassTool(Icons.Rounded.Replay10, onClick = { onSkipBy(-10_000) })
                GlassTool(Icons.Rounded.Lyrics, onClick = onLyrics)
                GlassTool(Icons.Rounded.Equalizer, onClick = onEqualizer)
                GlassTool(
                    Icons.Rounded.Bedtime,
                    badge = sleepBadge(sleepTimer),
                    active = sleepTimer.active,
                    onClick = { sheet = Sheet.SLEEP },
                )
                GlassTool(
                    Icons.Rounded.Speed,
                    badge = if (speed != 1f) speedLabel(speed) else null,
                    active = speed != 1f,
                    onClick = { onSpeed(nextSpeed(speed)) },
                )
                GlassTool(Icons.Rounded.Forward10, onClick = { onSkipBy(10_000) })
            }
            Spacer(Modifier.height(18.dp))
        }
    }

    sheet?.let { current ->
        ModalBottomSheet(
            onDismissRequest = { sheet = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = current != Sheet.QUEUE),
            containerColor = Juke.NightPanel,
            contentColor = Juke.Cream,
        ) {
            when (current) {
                Sheet.QUEUE -> QueueSheet(playback.upNext, covers, onQueueItem, onQueueRemove)
                Sheet.SLEEP -> SleepSheet(sleepTimer) { minutes ->
                    onSleepTimer(minutes)
                    sheet = null
                }
                Sheet.INFO -> InfoSheet(playback.track, playback.durationMs)
            }
        }
    }
}

// ---------------------------------------------------------------------------

@Composable
private fun rememberCoverAccent(cover: ImageBitmap?): Color? {
    val color by produceState<Color?>(null, cover) {
        value = cover?.let { bmp ->
            withContext(Dispatchers.Default) {
                runCatching {
                    val p = Palette.from(bmp.asAndroidBitmap()).maximumColorCount(12).generate()
                    val rgb = p.vibrantSwatch?.rgb ?: p.mutedSwatch?.rgb ?: p.dominantSwatch?.rgb
                    rgb?.let { Color(it) }
                }.getOrNull()
            }
        }
    }
    return color
}

private fun rpmLabel(speed: Float): String = when {
    speed >= 1.4f -> "78 об/мин"
    speed > 1.1f -> "45 об/мин"
    speed < 0.9f -> "16 об/мин"
    else -> "33⅓ об/мин"
}

private fun speedLabel(speed: Float): String = when {
    speed < 0.9f -> "0.75×"
    speed < 1.1f -> "1×"
    speed < 1.4f -> "1.25×"
    else -> "1.5×"
}

private fun nextSpeed(speed: Float): Float = when {
    speed < 0.9f -> 1f
    speed < 1.1f -> 1.25f
    speed < 1.4f -> 1.5f
    else -> 0.75f
}

private fun sleepLabel(t: SleepTimerUi): String {
    val endsAt = t.endsAtMs
    return when {
        t.endOfTrack -> "до конца"
        endsAt != null -> "${((endsAt - System.currentTimeMillis()) / 60_000).coerceAtLeast(0) + 1} мин"
        else -> "Таймер"
    }
}

private fun sleepBadge(t: SleepTimerUi): String? {
    val endsAt = t.endsAtMs
    return when {
        t.endOfTrack -> "трек"
        endsAt != null -> "${((endsAt - System.currentTimeMillis()) / 60_000).coerceAtLeast(0) + 1}м"
        else -> null
    }
}

/** Round frosted-glass button with an optional little badge (e.g. "25м", "1.25×"). */
@Composable
private fun GlassTool(icon: ImageVector, badge: String? = null, active: Boolean = false, onClick: () -> Unit) {
    val tint by animateColorAsState(if (active) Juke.NeonAmber else Juke.Chrome, label = "glassTint")
    val ring by animateColorAsState(if (active) Juke.NeonAmber else Color.White.copy(alpha = 0.14f), label = "glassRing")
    Box(contentAlignment = Alignment.TopEnd) {
        Box(
            Modifier
                .padding(top = 6.dp, end = 6.dp)
                .size(46.dp)
                .shadow(if (active) 12.dp else 0.dp, CircleShape, ambientColor = Juke.NeonAmber, spotColor = Juke.NeonAmber)
                .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.03f))), CircleShape)
                .border(1.dp, ring, CircleShape)
                .pressable(onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        }
        AnimatedVisibility(badge != null, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
            Text(
                badge.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = Juke.Night,
                modifier = Modifier
                    .background(Juke.NeonAmber, RoundedCornerShape(50))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            )
        }
    }
}

/** Star on the title card that pops when toggled. */
@Composable
private fun FavoriteButton(active: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val scale = remember { androidx.compose.animation.core.Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(active) {
        if (first) {
            first = false
            return@LaunchedEffect
        }
        scale.snapTo(0.4f)
        scale.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.35f, stiffness = 400f))
    }
    Icon(
        if (active) Icons.Rounded.Star else Icons.Rounded.StarBorder,
        contentDescription = "Избранное",
        tint = if (active) Juke.Cherry else Juke.InkSoft,
        modifier = modifier
            .size(30.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .pressable(onToggle),
    )
}

/** Glowing neon progress groove with a chrome knob; tap or drag to seek. */
@Composable
private fun NeonSeekBar(progress: Float, color: Color, onDrag: (Float?) -> Unit, onSeek: (Float) -> Unit) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val seek by androidx.compose.runtime.rememberUpdatedState(onSeek)
    val dragCb by androidx.compose.runtime.rememberUpdatedState(onDrag)
    val knob by androidx.compose.animation.core.animateFloatAsState(if (drag != null) 1.45f else 1f, label = "knob")
    val shown = drag ?: progress
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(34.dp)
            .pointerInput(Unit) {
                detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        drag = (it.x / size.width).coerceIn(0f, 1f)
                        dragCb(drag)
                    },
                    onDragEnd = {
                        drag?.let(seek)
                        drag = null
                        dragCb(null)
                    },
                    onDragCancel = {
                        drag = null
                        dragCb(null)
                    },
                ) { change, _ ->
                    change.consume()
                    drag = (change.position.x / size.width).coerceIn(0f, 1f)
                    dragCb(drag)
                }
            },
    ) {
        val pad = 14.dp.toPx()
        val w = size.width - pad * 2
        val cy = size.height / 2
        val h = 5.dp.toPx()
        val x = pad + w * shown
        drawRoundRect(Color.White.copy(alpha = 0.08f), Offset(pad, cy - h / 2), androidx.compose.ui.geometry.Size(w, h), androidx.compose.ui.geometry.CornerRadius(h))
        drawRoundRect(color.copy(alpha = 0.25f), Offset(pad, cy - h * 1.3f), androidx.compose.ui.geometry.Size(x - pad, h * 2.6f), androidx.compose.ui.geometry.CornerRadius(h * 1.3f))
        drawRoundRect(
            Brush.horizontalGradient(listOf(color.copy(alpha = 0.5f), color), startX = pad, endX = x.coerceAtLeast(pad + 1f)),
            Offset(pad, cy - h / 2), androidx.compose.ui.geometry.Size(x - pad, h), androidx.compose.ui.geometry.CornerRadius(h),
        )
        drawCircle(color.copy(alpha = 0.3f), 13.dp.toPx() * knob, Offset(x, cy))
        drawCircle(Juke.chrome(), 8.dp.toPx() * knob, Offset(x, cy))
        drawCircle(color, 3.dp.toPx() * knob, Offset(x, cy))
    }
}

@Composable
private fun RoundIcon(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier
            .size(42.dp)
            .background(Juke.Night.copy(alpha = 0.5f), CircleShape)
            .border(1.dp, Juke.ChromeDark.copy(alpha = 0.5f), CircleShape)
            .pressable(onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Tool(symbol: ImageVector, label: String, active: Boolean = false, onClick: () -> Unit) {
    val color by animateColorAsState(if (active) Juke.NeonAmber else Juke.Mist, label = "tool")
    Column(
        Modifier.width(54.dp).pressable(onClick).padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = symbol,
            transitionSpec = { (scaleIn() + fadeIn()) togetherWith (scaleOut() + fadeOut()) },
            label = "toolSymbol",
        ) {
            Icon(it, null, tint = color, modifier = Modifier.size(24.dp))
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
fun BigPlayButton(playing: Boolean, onClick: () -> Unit, size: Int = 76) {
    Box(
        Modifier
            .size(size.dp)
            .shadow(18.dp, CircleShape, ambientColor = Juke.NeonRed, spotColor = Juke.NeonRed)
            .background(Brush.radialGradient(listOf(Juke.NeonRed, Juke.Cherry, Juke.CherryDark)), CircleShape)
            .border(3.dp, Juke.chrome(), CircleShape)
            .pressable(onClick),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(playing, label = "playPause") { isPlaying ->
            PlayerIconView(if (isPlaying) PlayerIcon.PAUSE else PlayerIcon.PLAY, Juke.Cream, (size * 0.38f).dp)
        }
    }
}

@Composable
private fun SmallControl(icon: PlayerIcon, onClick: () -> Unit) {
    Box(Modifier.size(52.dp).pressable(onClick), contentAlignment = Alignment.Center) {
        PlayerIconView(icon, Juke.Cream, 28.dp)
    }
}

@Composable
private fun ToggleIcon(icon: PlayerIcon, active: Boolean, onClick: () -> Unit) {
    val color by animateColorAsState(if (active) Juke.NeonAmber else Juke.InkSoft, label = "toggle")
    Column(
        Modifier.size(48.dp).pressable(onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PlayerIconView(icon, color, 24.dp)
        AnimatedVisibility(active) {
            Box(Modifier.padding(top = 4.dp).size(4.dp).background(Juke.NeonAmber, CircleShape))
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, color = Juke.NeonAmber, modifier = Modifier.padding(bottom = 10.dp))
}

@Composable
private fun QueueSheet(
    upNext: List<QueueEntry>,
    covers: Map<String, String>,
    onPlay: (QueueEntry) -> Unit,
    onRemove: (QueueEntry) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        SheetTitle("Далее в очереди · ${upNext.size}")
        if (upNext.isEmpty()) {
            Text("Очередь пуста", color = Juke.Mist, modifier = Modifier.padding(vertical = 24.dp))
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
                        .background(Juke.Night.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .border(1.dp, Juke.ChromeDark.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .pressable({ onPlay(entry) })
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VinylRecord(size = 38.dp, spinning = false, coverPath = covers[entry.track.key])
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            entry.track.title,
                            color = Juke.Cream,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SourceEmblem(entry.track.source, 12.dp)
                            Spacer(Modifier.width(4.dp))
                            Text(
                                entry.track.performer.ifBlank { "—" },
                                color = Juke.Mist,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    Box(Modifier.size(36.dp).pressable({ onRemove(entry) }), contentAlignment = Alignment.Center) {
                        PlayerIconView(PlayerIcon.CLOSE, Juke.InkSoft, 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepSheet(current: SleepTimerUi, onPick: (Int?) -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SheetTitle("Таймер сна")
        Text("Музыка плавно затихнет и встанет на паузу", style = MaterialTheme.typography.bodySmall, color = Juke.Mist)
        listOf(15, 30, 45, 60, 90).chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { m ->
                    JukeButton("$m мин", { onPick(m) }, Modifier.weight(1f), style = ButtonStyle.CHROME)
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        JukeButton("До конца трека", { onPick(0) })
        AnimatedVisibility(current.active, enter = slideInVertically() + fadeIn(), exit = slideOutVertically() + fadeOut()) {
            JukeButton("Выключить таймер", { onPick(null) }, style = ButtonStyle.CHROME)
        }
    }
}

@Composable
private fun InfoSheet(track: Track?, durationMs: Long) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SheetTitle("О треке")
        if (track == null) {
            Text("Ничего не играет", color = Juke.Mist)
            return@Column
        }
        InfoLine("Название", track.title)
        InfoLine("Исполнитель", track.performer.ifBlank { "—" })
        InfoLine("Длительность", formatMs(if (durationMs > 0) durationMs else track.durationSec * 1000L))
        InfoLine("Источник", if (track.source == TrackSource.TELEGRAM) "Telegram (чат с ботом)" else "Яндекс Музыка · «Мне нравится»")
        if (track.sizeBytes > 0) InfoLine("Размер", "%.1f МБ".format(track.sizeBytes / 1_048_576.0))
        InfoLine("На телефоне", if (track.localPath != null) "сохранён" else "нет, играет из сети")
        Spacer(Modifier.height(6.dp))
        JukeButton("Поделиться", {
            val base = listOf(track.performer, track.title).filter { it.isNotBlank() }.joinToString(" — ")
            val text = if (track.source == TrackSource.YANDEX) "$base\nhttps://music.yandex.ru/track/${track.remoteId}" else base
            context.startActivity(
                Intent.createChooser(
                    Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text),
                    "Поделиться треком",
                ),
            )
        })
        if (track.source == TrackSource.YANDEX) {
            JukeButton(
                "Открыть в Яндекс Музыке",
                { uri.openUri("https://music.yandex.ru/track/${track.remoteId}") },
                style = ButtonStyle.CHROME,
            )
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Juke.Mist, modifier = Modifier.width(120.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Juke.Cream)
    }
}

internal fun formatMs(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
