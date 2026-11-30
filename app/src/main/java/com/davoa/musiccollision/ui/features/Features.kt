@file:OptIn(ExperimentalMaterial3Api::class)

package com.davoa.musiccollision.ui.features

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.davoa.musiccollision.LyricsUi
import com.davoa.musiccollision.data.Stats
import com.davoa.musiccollision.data.StatsPeriod
import com.davoa.musiccollision.player.EqPresets
import com.davoa.musiccollision.player.EqUi
import com.davoa.musiccollision.ui.components.pressable

/** Colours/fonts so the shared feature screens fit every theme. */
data class FeatureStyle(
    val sheet: Color,
    val card: Color,
    val text: Color,
    val textDim: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val title: TextStyle,
    val glow: Boolean = false,
)

// ===========================================================================
// Spectrum visualizer
// ===========================================================================

/** Real spectrum bars (needs the visualizer switched on in settings). */
@Composable
fun SpectrumBars(levels: FloatArray, colors: List<Color>, modifier: Modifier = Modifier, mirrored: Boolean = false) {
    Canvas(modifier) {
        val n = levels.size
        if (n == 0) return@Canvas
        val gap = size.width / n * 0.25f
        val w = size.width / n - gap
        val brush = Brush.verticalGradient(colors)
        for (i in 0 until n) {
            val v = levels[i].coerceIn(0.02f, 1f)
            val h = size.height * v * (if (mirrored) 0.5f else 1f)
            val x = i * (w + gap) + gap / 2
            if (mirrored) {
                drawRoundRect(brush, Offset(x, size.height / 2 - h), Size(w, h * 2), CornerRadius(w / 2))
            } else {
                drawRoundRect(brush, Offset(x, size.height - h), Size(w, h), CornerRadius(w / 2))
            }
        }
    }
}

// ===========================================================================
// Equalizer
// ===========================================================================

@Composable
fun EqualizerSheet(
    eq: EqUi,
    style: FeatureStyle,
    onDismiss: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onPreset: (String) -> Unit,
    onBand: (Int, Int) -> Unit,
    onBass: (Int) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = style.sheet,
        contentColor = style.text,
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Эквалайзер", style = style.title, color = style.accent, modifier = Modifier.weight(1f))
                Switch(
                    checked = eq.enabled,
                    onCheckedChange = onEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = style.accent, checkedThumbColor = style.onAccent),
                )
            }
            if (!eq.available) {
                Text("Этот телефон не даёт приложениям эквалайзер", color = style.textDim, modifier = Modifier.padding(vertical = 24.dp))
                return@Column
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                items((EqPresets.all.keys + EqPresets.CUSTOM).toList()) { name ->
                    val selected = eq.preset == name && eq.enabled
                    val bg by animateColorAsState(if (selected) style.accent else style.card, label = "preset")
                    Text(
                        name,
                        color = if (selected) style.onAccent else style.text,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(bg)
                            .pressable({ if (name != EqPresets.CUSTOM) onPreset(name) })
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            // vertical band sliders
            Row(
                Modifier.fillMaxWidth().height(220.dp).graphicsLayer { alpha = if (eq.enabled) 1f else 0.45f },
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                eq.bands.forEach { band ->
                    BandSlider(
                        value = band.levelMb,
                        min = eq.minMb,
                        max = eq.maxMb,
                        label = if (band.centerHz >= 1000) "${band.centerHz / 1000}к" else "${band.centerHz}",
                        style = style,
                        onChange = { onBand(band.index, it) },
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("Усиление баса", color = style.text, style = MaterialTheme.typography.titleSmall)
            var bass by remember(eq.bass) { mutableStateOf(eq.bass.toFloat()) }
            Slider(
                value = bass,
                onValueChange = { bass = it },
                onValueChangeFinished = { onBass(bass.toInt()) },
                valueRange = 0f..1000f,
                colors = SliderDefaults.colors(thumbColor = style.accent, activeTrackColor = style.accent, inactiveTrackColor = style.card),
            )
        }
    }
}

@Composable
private fun BandSlider(value: Int, min: Int, max: Int, label: String, style: FeatureStyle, onChange: (Int) -> Unit) {
    var drag by remember { mutableStateOf<Int?>(null) }
    val change by rememberUpdatedState(onChange)
    val shown = drag ?: value
    val frac by animateFloatAsState(((shown - min).toFloat() / (max - min)).coerceIn(0f, 1f), tween(if (drag != null) 0 else 250), label = "band")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${if (shown > 0) "+" else ""}${shown / 100}", color = style.textDim, style = MaterialTheme.typography.labelSmall)
        Canvas(
            Modifier
                .width(36.dp)
                .weight(1f)
                .padding(vertical = 6.dp)
                .pointerInput(min, max) {
                    fun toLevel(y: Float) = (min + (1f - (y / size.height).coerceIn(0f, 1f)) * (max - min)).toInt()
                    detectVerticalDragGestures(
                        onDragStart = { drag = toLevel(it.y) },
                        onDragEnd = { drag?.let(change); drag = null },
                        onDragCancel = { drag = null },
                    ) { ch, _ ->
                        ch.consume()
                        drag = toLevel(ch.position.y)
                    }
                }
                .pointerInput(min, max) {
                    detectTapGestures { change((min + (1f - (it.y / size.height).coerceIn(0f, 1f)) * (max - min)).toInt()) }
                },
        ) {
            val cx = size.width / 2
            val tw = 6.dp.toPx()
            drawRoundRect(style.card, Offset(cx - tw / 2, 0f), Size(tw, size.height), CornerRadius(tw / 2))
            val zeroY = size.height * (1f - (0f - min) / (max - min))
            val y = size.height * (1f - frac)
            drawRoundRect(
                Brush.verticalGradient(listOf(style.accent2, style.accent)),
                Offset(cx - tw / 2, minOf(y, zeroY)),
                Size(tw, kotlin.math.abs(zeroY - y)),
                CornerRadius(tw / 2),
            )
            if (style.glow) drawCircle(style.accent.copy(alpha = 0.3f), 14.dp.toPx(), Offset(cx, y))
            drawCircle(style.accent, 9.dp.toPx(), Offset(cx, y))
            drawCircle(Color.White, 3.dp.toPx(), Offset(cx, y))
        }
        Text(label, color = style.textDim, style = MaterialTheme.typography.labelSmall)
    }
}

// ===========================================================================
// Lyrics
// ===========================================================================

@Composable
fun LyricsSheet(
    state: LyricsUi,
    positionMs: Long,
    style: FeatureStyle,
    onRequest: () -> Unit,
    onSeek: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(Unit) { onRequest() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = style.sheet,
        contentColor = style.text,
    ) {
        Column(Modifier.fillMaxWidth().height(560.dp).padding(horizontal = 20.dp)) {
            Text("Текст песни", style = style.title, color = style.accent)
            Spacer(Modifier.height(8.dp))
            AnimatedContent(state, transitionSpec = { fadeIn() togetherWith fadeOut() }, contentKey = { it::class }, label = "lyrics") { st ->
                when (st) {
                    is LyricsUi.Ready -> LyricsBody(st.lyrics, positionMs, style, onSeek)
                    is LyricsUi.NotFound -> Center("Текст для этой песни не нашёлся", style)
                    is LyricsUi.Loading, LyricsUi.Idle -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = style.accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun Center(text: String, style: FeatureStyle) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = style.textDim, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LyricsBody(lyrics: com.davoa.musiccollision.data.Lyrics, positionMs: Long, style: FeatureStyle, onSeek: (Long) -> Unit) {
    val list = rememberLazyListState()
    val current = if (lyrics.synced) lyrics.lines.indexOfLast { it.timeMs in 0..positionMs + 300 } else -1
    LaunchedEffect(current) {
        if (current >= 0) list.animateScrollToItem((current - 3).coerceAtLeast(0))
    }
    Column {
        LazyColumn(Modifier.weight(1f), state = list, contentPadding = PaddingValues(vertical = 12.dp)) {
            itemsIndexed(lyrics.lines) { i, line ->
                val active = i == current
                val past = lyrics.synced && i < current
                val color by animateColorAsState(
                    when {
                        !lyrics.synced -> style.text
                        active -> style.accent
                        past -> style.textDim.copy(alpha = 0.6f)
                        else -> style.textDim
                    },
                    label = "line",
                )
                Text(
                    line.text.ifBlank { "♪" },
                    color = color,
                    fontSize = if (lyrics.synced) 20.sp else 16.sp,
                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                    lineHeight = 27.sp,
                    softWrap = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .padding(end = 8.dp)
                        .then(if (lyrics.synced && line.timeMs >= 0) Modifier.pressable({ onSeek(line.timeMs) }) else Modifier),
                )
            }
        }
        Text(
            (if (lyrics.synced) "Нажми на строку — перемотка · " else "") + "источник: ${lyrics.source}",
            color = style.textDim,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(vertical = 10.dp),
        )
    }
}

// ===========================================================================
// Sound settings (crossfade + visualizer)
// ===========================================================================

@Composable
fun SoundSettings(
    crossfadeSec: Int,
    onCrossfade: (Int) -> Unit,
    visualizerOn: Boolean,
    onVisualizer: (Boolean) -> Unit,
    onOpenEqualizer: () -> Unit,
    style: FeatureStyle,
    sfx: Boolean = true,
    onSfx: (Boolean) -> Unit = {},
    tape: Boolean = false,
    onTape: (Boolean) -> Unit = {},
    cassetteNotif: Boolean = false,
    onCassetteNotif: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onVisualizer(true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Плавный переход", color = style.text, style = MaterialTheme.typography.titleSmall)
                Text(
                    if (crossfadeSec == 0) "Выключен" else "Затухание и нарастание: $crossfadeSec с",
                    color = style.textDim,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        var cf by remember(crossfadeSec) { mutableStateOf(crossfadeSec.toFloat()) }
        Slider(
            value = cf,
            onValueChange = { cf = it },
            onValueChangeFinished = { onCrossfade(cf.toInt()) },
            valueRange = 0f..12f,
            steps = 11,
            colors = SliderDefaults.colors(thumbColor = style.accent, activeTrackColor = style.accent, inactiveTrackColor = style.card),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Визуализатор", color = style.text, style = MaterialTheme.typography.titleSmall)
                Text(
                    "Столбики по настоящему звуку. Android попросит доступ к микрофону — запись не ведётся, так система разрешает читать спектр.",
                    color = style.textDim,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(
                checked = visualizerOn,
                onCheckedChange = { on ->
                    if (!on) {
                        onVisualizer(false)
                    } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        onVisualizer(true)
                    } else {
                        permission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                colors = SwitchDefaults.colors(checkedTrackColor = style.accent, checkedThumbColor = style.onAccent),
            )
        }
        ToggleRow("Звуки техники", "Щелчки клавиш и стук кассеты, монетка и игла в автомате", sfx, onSfx, style)
        ToggleRow("Эффект старой плёнки", "Тихое шипение и лёгкое «плавание» звука, как у кассеты", tape, onTape, style)
        ToggleRow("Кассетное уведомление", "Своё уведомление в виде кассеты вместо стандартного плеера", cassetteNotif, onCassetteNotif, style)
        Text(
            "Эквалайзер →",
            color = style.accent,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.pressable(onOpenEqualizer).padding(vertical = 6.dp),
        )
    }
}

// ===========================================================================
// Statistics ("Wrapped")
// ===========================================================================

@Composable
fun StatsScreen(
    stats: Stats?,
    period: StatsPeriod,
    onPeriod: (StatsPeriod) -> Unit,
    onClear: () -> Unit,
    style: FeatureStyle,
    header: @Composable () -> Unit,
) {
    LaunchedEffect(Unit) { onPeriod(period) }
    var confirmClear by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        header()
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(StatsPeriod.entries.toList()) { p ->
                val sel = p == period
                val bg by animateColorAsState(if (sel) style.accent else style.card, label = "period")
                Text(
                    p.title,
                    color = if (sel) style.onAccent else style.text,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).pressable({ onPeriod(p) }).padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        if (stats == null) {
            Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = style.accent) }
            return@Column
        }
        if (stats.plays == 0) {
            Text(
                "Пока пусто. Трек засчитывается после 30 секунд прослушивания — включай музыку, и здесь появятся твои итоги.",
                color = style.textDim,
                modifier = Modifier.padding(vertical = 30.dp),
                textAlign = TextAlign.Center,
            )
            return@Column
        }
        // Big "wrapped" card
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Brush.linearGradient(listOf(style.accent, style.accent2)))
                .padding(22.dp),
        ) {
            Text("Ты слушал", color = style.onAccent.copy(alpha = 0.8f), style = MaterialTheme.typography.titleSmall)
            CountUp(stats.totalMinutes, " мин", style.onAccent)
            Text(
                "${stats.plays} прослушиваний · ${stats.uniqueTracks} разных треков",
                color = style.onAccent.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiniStat("Серия", "${stats.streakDays} дн.", style, Modifier.weight(1f))
            MiniStat("Любимый час", stats.favoriteHour?.let { "%02d:00".format(it) } ?: "—", style, Modifier.weight(1f))
            MiniStat("Из Telegram", "${(stats.telegramShare * 100).toInt()}%", style, Modifier.weight(1f))
        }
        Text("Топ треков", style = style.title, color = style.accent)
        stats.topTracks.forEachIndexed { i, t -> RankRow(i, t.name, t.sub, "${t.count}×", style, i.toFloat() / stats.topTracks.size, t.count.toFloat() / stats.topTracks.first().count) }
        Text("Топ исполнителей", style = style.title, color = style.accent)
        stats.topArtists.forEachIndexed { i, t -> RankRow(i, t.name, t.sub, "${t.count}×", style, i.toFloat() / stats.topArtists.size, t.count.toFloat() / stats.topArtists.first().count) }
        Text(
            if (confirmClear) "Нажми ещё раз, чтобы удалить всю историю" else "Очистить историю",
            color = if (confirmClear) style.accent else style.textDim,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.CenterHorizontally).pressable({
                if (confirmClear) {
                    onClear()
                    confirmClear = false
                } else confirmClear = true
            }).padding(16.dp),
        )
    }
}

@Composable
private fun CountUp(target: Int, suffix: String, color: Color) {
    val anim = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(target) { anim.snapTo(0f); anim.animateTo(target.toFloat(), tween(1200)) }
    Text("${anim.value.toInt()}$suffix", color = color, fontSize = 48.sp, fontWeight = FontWeight.Black)
}

@Composable
private fun MiniStat(label: String, value: String, style: FeatureStyle, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(14.dp)).background(style.card).padding(12.dp)) {
        Text(label, color = style.textDim, style = MaterialTheme.typography.labelSmall)
        Text(value, color = style.text, style = MaterialTheme.typography.titleLarge, maxLines = 1)
    }
}

@Composable
private fun RankRow(index: Int, title: String, sub: String, value: String, style: FeatureStyle, delayFrac: Float, fill: Float) {
    val anim = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(fill) { anim.animateTo(fill, tween(700, delayMillis = (delayFrac * 400).toInt())) }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(style.card)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("${index + 1}", color = style.accent, fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(30.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = style.text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (sub.isNotBlank()) Text(sub, color = style.textDim, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(5.dp))
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(style.sheet)) {
                Box(Modifier.fillMaxWidth(anim.value).height(4.dp).clip(CircleShape).background(Brush.horizontalGradient(listOf(style.accent2, style.accent))))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(value, color = style.text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun ToggleRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit, style: FeatureStyle) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = style.text, style = MaterialTheme.typography.titleSmall)
            Text(sub, color = style.textDim, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = style.accent, checkedThumbColor = style.onAccent),
        )
    }
}

/** Save / restore favourites, history and settings to a file of your choice. */
@Composable
fun BackupSection(style: FeatureStyle, onExport: (android.net.Uri) -> Unit, onImport: (android.net.Uri) -> Unit) {
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let(onExport) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let(onImport) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Избранное, история прослушиваний, тема, эквалайзер и другие настройки. Ключи и входы в аккаунты не сохраняются.",
            color = style.textDim,
            style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BackupButton("Сохранить копию", style, Modifier.weight(1f)) {
                val date = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
                save.launch("music-collision-$date.json")
            }
            BackupButton("Восстановить", style, Modifier.weight(1f)) { open.launch(arrayOf("application/json", "*/*")) }
        }
    }
}

@Composable
private fun BackupButton(text: String, style: FeatureStyle, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(RoundedCornerShape(50)).background(style.card).pressable(onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = style.accent, style = MaterialTheme.typography.labelLarge)
    }
}
