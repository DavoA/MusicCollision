package com.davoa.musiccollision.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PlayerIcon(val vector: ImageVector) {
    PLAY(Icons.Rounded.PlayArrow),
    PAUSE(Icons.Rounded.Pause),
    NEXT(Icons.Rounded.SkipNext),
    PREVIOUS(Icons.Rounded.SkipPrevious),
    SHUFFLE(Icons.Rounded.Shuffle),
    REPEAT(Icons.Rounded.Repeat),
    REPEAT_ONE(Icons.Rounded.RepeatOne),
    @Suppress("DEPRECATION")
    QUEUE(Icons.Rounded.QueueMusic),
    SHELF(Icons.Rounded.LibraryMusic),
    RECORD(Icons.Rounded.Album),
    SETTINGS(Icons.Rounded.Tune),
    CLOSE(Icons.Rounded.Close),
    STATS(Icons.Rounded.Insights),
    SEARCH(Icons.Rounded.Search),
}

@Composable
fun PlayerIconView(icon: PlayerIcon, color: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Icon(icon.vector, contentDescription = null, tint = color, modifier = modifier.size(size))
}

@Composable
fun JukeIcon(vector: ImageVector, color: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Icon(vector, contentDescription = null, tint = color, modifier = modifier.size(size))
}
