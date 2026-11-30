package com.davoa.musiccollision.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.davoa.musiccollision.ui.components.pressable
import com.davoa.musiccollision.ui.theme.Saloon

enum class Tab(val title: String, val icon: PlayerIcon) {
    SHELF("Полка", PlayerIcon.SHELF),
    NOW("Играет", PlayerIcon.RECORD),
    SETTINGS("Настройки", PlayerIcon.SETTINGS),
}

/** Tabs + mini player + animated switching between screens. */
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

    Column(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (targetState == Tab.NOW || initialState == Tab.NOW) {
                    // Now Playing rises from the bottom like opening the turntable lid
                    if (targetState == Tab.NOW) {
                        (slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it / 2 } + fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut(tween(150))
                    } else {
                        fadeIn(tween(250)) togetherWith (slideOutVertically { it / 2 } + fadeOut())
                    }
                } else {
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut())
                }
            },
            modifier = Modifier.weight(1f),
            label = "tabs",
        ) { current ->
            Box(Modifier.fillMaxSize()) { content(current) }
        }

        AnimatedVisibility(
            visible = tab != Tab.NOW && playback.track != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
        ) {
            MiniPlayer(playback, coverPath, onOpen = { onTab(Tab.NOW) }, onToggle = onToggle, onNext = onNext)
        }

        BottomBar(tab, onTab)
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
    val pullUp = remember { mutableFloatStateOf(0f) }
    val progress = if (playback.durationMs > 0) playback.positionMs.toFloat() / playback.durationMs else 0f

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .shadow(12.dp, RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(listOf(Saloon.Burgundy, Saloon.WoodDarkest)),
                RoundedCornerShape(14.dp),
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { if (pullUp.floatValue < -60f) onOpen(); pullUp.floatValue = 0f },
                    onDragCancel = { pullUp.floatValue = 0f },
                ) { _, dy -> pullUp.floatValue += dy }
            }
            .pressable(onOpen),
    ) {
        // progress line
        Box(Modifier.fillMaxWidth().height(3.dp).background(Saloon.WoodDarkest)) {
            Box(
                Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Brush.horizontalGradient(listOf(Saloon.Whiskey, Saloon.Brass))),
            )
        }
        Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            VinylRecord(size = 46.dp, spinning = playback.isPlaying, coverPath = coverPath)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    playback.track?.title.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    color = Saloon.Cream,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (playback.isBuffering) "ставим иглу…" else playback.track?.performer?.ifBlank { null } ?: "Music Collision",
                    style = MaterialTheme.typography.bodySmall,
                    color = Saloon.ParchmentDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BigPlayButton(playback.isPlaying, onToggle, size = 44)
            Box(Modifier.size(44.dp).pressable(onNext), contentAlignment = Alignment.Center) {
                PlayerIconView(PlayerIcon.NEXT, Saloon.Cream, 22.dp)
            }
        }
    }
}

@Composable
private fun BottomBar(tab: Tab, onTab: (Tab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Saloon.WoodDarkest, Saloon.WoodDarkest.copy(alpha = 0.95f))))
            .padding(top = 6.dp, bottom = 8.dp),
    ) {
        Tab.entries.forEach { t ->
            val selected = t == tab
            val color by animateColorAsState(if (selected) Saloon.Brass else Saloon.InkSoft, label = "tabColor")
            val underline by animateDpAsState(
                if (selected) 28.dp else 0.dp,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "underline",
            )
            Column(
                Modifier.weight(1f).pressable({ onTab(t) }).padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PlayerIconView(t.icon, color, 24.dp)
                Spacer(Modifier.height(3.dp))
                Text(t.title, style = MaterialTheme.typography.labelMedium, color = color)
                Spacer(Modifier.height(3.dp))
                Box(Modifier.width(underline).height(2.dp).background(Saloon.Brass, RoundedCornerShape(1.dp)))
            }
        }
    }
}
