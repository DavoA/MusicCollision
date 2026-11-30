package com.davoa.musiccollision.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.ui.components.PlayerIcon
import com.davoa.musiccollision.ui.components.PlayerIconView
import com.davoa.musiccollision.ui.components.VinylRecord
import com.davoa.musiccollision.ui.components.glow
import com.davoa.musiccollision.ui.components.jukeBackground
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.davoa.musiccollision.ui.components.neonOutline
import com.davoa.musiccollision.ui.components.pressable
import com.davoa.musiccollision.ui.components.rememberNeonColor
import com.davoa.musiccollision.ui.theme.Juke

enum class Tab(val title: String, val icon: PlayerIcon) {
    SHELF("Пластинки", PlayerIcon.SHELF),
    SEARCH("Поиск", PlayerIcon.SEARCH),
    NOW("Играет", PlayerIcon.RECORD),
    STATS("Итоги", PlayerIcon.STATS),
    SETTINGS("Настройки", PlayerIcon.SETTINGS),
}

/** Screens + mini player + chrome selector buttons at the bottom. */
@Composable
fun MainScaffold(
    tab: Tab,
    onTab: (Tab) -> Unit,
    playback: PlaybackUi,
    coverPath: String?,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    content: @Composable (Tab) -> Unit,
) {
    BackHandler(enabled = tab != Tab.SHELF) { onTab(Tab.SHELF) }

    // The player opens as a sheet over everything, so nothing underneath moves while it slides.
    var lastTab by remember { mutableStateOf(Tab.SHELF) }
    if (tab != Tab.NOW) lastTab = tab

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = lastTab,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally { if (forward) it else -it } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (forward) -it / 2 else it / 2 } + fadeOut())
                },
                modifier = Modifier.weight(1f),
                label = "tabs",
            ) { current ->
                Box(Modifier.fillMaxSize()) { content(current) }
            }

            AnimatedVisibility(
                visible = playback.track != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                MiniPlayer(playback, coverPath, onOpen = { onTab(Tab.NOW) }, onToggle = onToggle, onNext = onNext)
            }

            SelectorBar(tab, onTab)
        }

        AnimatedVisibility(
            visible = tab == Tab.NOW,
            enter = slideInVertically(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(150)),
            exit = slideOutVertically(tween(280)) { it } + fadeOut(tween(280)),
        ) {
            Box(Modifier.fillMaxSize().jukeBackground()) { content(Tab.NOW) }
        }
    }
}

@Composable
private fun MiniPlayer(
    playback: PlaybackUi,
    coverPath: String?,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
) {
    val neon by rememberNeonColor()
    val pullUp = remember { mutableFloatStateOf(0f) }
    val progress = if (playback.durationMs > 0) playback.positionMs.toFloat() / playback.durationMs else 0f

    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(14.dp, RoundedCornerShape(30.dp))
            .background(Brush.horizontalGradient(listOf(Juke.NightRaised, Juke.Night)), RoundedCornerShape(30.dp))
            .neonOutline(neon, 30.dp, 0.7f)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (pullUp.floatValue < -60f) onOpen()
                        pullUp.floatValue = 0f
                    },
                    onDragCancel = { pullUp.floatValue = 0f },
                ) { _, dy -> pullUp.floatValue += dy }
            }
            .pressable(onOpen),
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            VinylRecord(size = 46.dp, spinning = playback.isPlaying, coverPath = coverPath)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    playback.track?.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = Juke.Cream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (playback.isBuffering) "опускаем иглу…" else playback.track?.performer?.ifBlank { null } ?: "Music Collision",
                    style = MaterialTheme.typography.bodySmall,
                    color = Juke.Mist,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Box(Modifier.fillMaxWidth().height(3.dp).background(Juke.Night, RoundedCornerShape(2.dp))) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .background(neon, RoundedCornerShape(2.dp)),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            BigPlayButton(playback.isPlaying, onToggle, size = 46)
            Box(Modifier.size(44.dp).pressable(onNext), contentAlignment = Alignment.Center) {
                PlayerIconView(PlayerIcon.NEXT, Juke.Chrome, 22.dp)
            }
        }
    }
}

/** Three round chrome push buttons; the active one is pressed in and lights up red. */
@Composable
private fun SelectorBar(tab: Tab, onTab: (Tab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Juke.NightPanel, Juke.Night)))
            .padding(top = 8.dp, bottom = 10.dp),
    ) {
        Tab.entries.forEach { t ->
            val selected = t == tab
            val depth by animateDpAsState(if (selected) 3.dp else 0.dp, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "depth")
            val labelColor by animateColorAsState(if (selected) Juke.NeonRed else Juke.Mist, label = "tabLabel")
            Column(
                Modifier.weight(1f).pressable({ onTab(t) }),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .offset(y = depth)
                        .size(46.dp)
                        .shadow(if (selected) 2.dp else 8.dp, CircleShape)
                        .background(
                            if (selected) Brush.radialGradient(listOf(Juke.NeonRed, Juke.Cherry, Juke.CherryDark)) else Juke.chrome(),
                            CircleShape,
                        )
                        .border(2.dp, Juke.ChromeDark, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayerIconView(t.icon, if (selected) Juke.Cream else Juke.Ink, 22.dp)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    t.title,
                    style = MaterialTheme.typography.labelMedium.copy(shadow = if (selected) glow(Juke.NeonRed, 14f) else null),
                    color = labelColor,
                )
            }
        }
    }
}
