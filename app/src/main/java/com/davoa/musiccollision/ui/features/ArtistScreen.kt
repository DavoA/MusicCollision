@file:OptIn(ExperimentalMaterial3Api::class)

package com.davoa.musiccollision.ui.features

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.ArtistUi
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.SortMode
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.data.TrackSource
import com.davoa.musiccollision.ui.components.EqualizerBars
import com.davoa.musiccollision.ui.components.SourceEmblem
import com.davoa.musiccollision.ui.components.pressable
import com.davoa.musiccollision.ui.components.rememberCover
import com.davoa.musiccollision.yandex.YandexAlbum

/** Full-screen artist page over everything; slides in from the right. */
@Composable
fun ArtistOverlay(
    state: ArtistUi?,
    style: FeatureStyle,
    covers: Map<String, String>,
    playback: PlaybackUi,
    favorites: Set<String>,
    likedKeys: Set<String>,
    onClose: () -> Unit,
    onPlay: (List<Track>, Int) -> Unit,
    onAlbum: (YandexAlbum) -> Unit,
    onCloseAlbum: () -> Unit,
    onFavorite: (Track) -> Unit,
    onLike: (Track) -> Unit,
) {
    AnimatedVisibility(
        visible = state != null,
        enter = slideInHorizontally { it } + fadeIn(),
        exit = slideOutHorizontally { it } + fadeOut(),
    ) {
        var last by remember { mutableStateOf(state) }
        if (state != null) last = state
        val st = last ?: return@AnimatedVisibility
        BackHandler { onClose() }
        val header = rememberCover(st.artist?.coverUrl)
        Box(Modifier.fillMaxSize().background(style.sheet)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    Box(Modifier.fillMaxWidth().height(300.dp)) {
                        if (header != null) {
                            Image(header, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(style.accent2, style.accent))), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Person, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(120.dp))
                            }
                        }
                        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, style.sheet.copy(alpha = 0.6f), style.sheet))))
                        Box(
                            Modifier.padding(12.dp).size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.4f)).pressable(onClose),
                            contentAlignment = Alignment.Center,
                        ) {
                            @Suppress("DEPRECATION")
                            Icon(Icons.Rounded.ArrowBack, null, tint = Color.White)
                        }
                        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                            Text(st.artist?.name ?: st.name, style = style.title.copy(fontSize = MaterialTheme.typography.displaySmall.fontSize), color = style.text)
                            val sub = listOfNotNull(
                                st.artist?.genres?.take(2)?.joinToString(", ")?.ifBlank { null },
                                st.artist?.likes?.takeIf { it > 0 }?.let { "♥ ${formatCount(it)}" },
                            ).joinToString(" · ")
                            if (sub.isNotBlank()) Text(sub, color = style.textDim, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                item {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val all = st.popular.ifEmpty { st.mine }
                        PillAction(Icons.Rounded.PlayArrow, "Слушать", style, filled = true) { onPlay(all, 0) }
                        PillAction(Icons.Rounded.Shuffle, "Вперемешку", style, filled = false) { onPlay(all.shuffled(), 0) }
                    }
                }
                if (st.loading) {
                    item { Box(Modifier.fillMaxWidth().padding(30.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = style.accent) } }
                }
                st.message?.let { msg -> item { Text(msg, color = style.textDim, modifier = Modifier.padding(16.dp)) } }

                if (st.popular.isNotEmpty()) {
                    item { Section("Песни", style) }
                    itemsIndexed(st.popular.take(30), key = { _, t -> "p" + t.key }) { i, t ->
                        TrackLine(i + 1, t, covers[t.key], style, playback, t.key in favorites, t.key in likedKeys, { onPlay(st.popular, i) }, { onFavorite(t) }, { onLike(t) })
                    }
                }
                if (st.albums.isNotEmpty()) {
                    item { Section("Альбомы", style) }
                    item {
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(st.albums, key = { it.id }) { a -> AlbumCard(a, style) { onAlbum(a) } }
                        }
                    }
                }
                if (st.mine.isNotEmpty()) {
                    item { Section("У тебя в библиотеке · ${st.mine.size}", style) }
                    itemsIndexed(st.mine, key = { _, t -> "m" + t.key }) { i, t ->
                        TrackLine(null, t, covers[t.key], style, playback, t.key in favorites, t.key in likedKeys, { onPlay(st.mine, i) }, { onFavorite(t) }, { onLike(t) })
                    }
                }
            }
        }

        st.album?.let { album ->
            ModalBottomSheet(
                onDismissRequest = onCloseAlbum,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = style.sheet,
                contentColor = style.text,
            ) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val cov = rememberCover(album.coverUrl)
                        Box(Modifier.size(84.dp).clip(RoundedCornerShape(8.dp)).background(style.card)) {
                            cov?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(album.title, style = style.title, color = style.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOfNotNull(album.year.takeIf { it > 0 }?.toString(), "${album.trackCount} треков").joinToString(" · "), color = style.textDim)
                        }
                        Box(Modifier.size(48.dp).clip(CircleShape).background(style.accent).pressable({ onPlay(st.albumTracks, 0) }), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = style.onAccent)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (st.albumLoading) {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = style.accent) }
                    }
                    LazyColumn(Modifier.height(420.dp)) {
                        itemsIndexed(st.albumTracks, key = { _, t -> "a" + t.key }) { i, t ->
                            TrackLine(i + 1, t, null, style, playback, t.key in favorites, t.key in likedKeys, { onPlay(st.albumTracks, i) }, { onFavorite(t) }, { onLike(t) })
                        }
                    }
                }
            }
        }
    }
}

private fun formatCount(n: Int): String = when {
    n >= 1_000_000 -> "%.1f млн".format(n / 1_000_000.0)
    n >= 1_000 -> "%.0f тыс.".format(n / 1_000.0)
    else -> n.toString()
}

@Composable
private fun Section(title: String, style: FeatureStyle) {
    Text(title, style = style.title, color = style.text, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp))
}

@Composable
private fun PillAction(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, style: FeatureStyle, filled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).background(if (filled) style.accent else style.card).pressable(onClick).padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (filled) style.onAccent else style.text, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = if (filled) style.onAccent else style.text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun AlbumCard(album: YandexAlbum, style: FeatureStyle, onClick: () -> Unit) {
    val cover = rememberCover(album.coverUrl)
    Column(Modifier.width(136.dp).pressable(onClick)) {
        Box(Modifier.size(136.dp).clip(RoundedCornerShape(8.dp)).background(style.card), contentAlignment = Alignment.Center) {
            if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(Icons.Rounded.MusicNote, null, tint = style.textDim, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(album.title, color = style.text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(listOfNotNull(album.year.takeIf { it > 0 }?.toString(), "${album.trackCount} тр.").joinToString(" · "), color = style.textDim, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TrackLine(
    number: Int?,
    t: Track,
    coverPath: String?,
    style: FeatureStyle,
    playback: PlaybackUi,
    fav: Boolean,
    liked: Boolean,
    onPlay: () -> Unit,
    onFav: () -> Unit,
    onLike: () -> Unit,
) {
    val current = playback.track?.key == t.key
    val cover = rememberCover(coverPath)
    Row(
        Modifier.fillMaxWidth().pressable(onPlay).padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number != null) {
            Box(Modifier.width(26.dp), contentAlignment = Alignment.Center) {
                if (current) EqualizerBars(playback.isPlaying, color = style.accent, height = 12.dp)
                else Text("$number", color = style.textDim, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.width(8.dp))
        }
        if (coverPath != null || number == null) {
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(5.dp)).background(style.card), contentAlignment = Alignment.Center) {
                if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Rounded.MusicNote, null, tint = style.textDim)
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(t.title, color = if (current) style.accent else style.text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                SourceEmblem(t.source, 11.dp)
                Spacer(Modifier.width(4.dp))
                Text(listOfNotNull(t.performer.ifBlank { null }, t.durationText.takeIf { t.durationSec > 0 }).joinToString(" · "), color = style.textDim, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Box(Modifier.size(38.dp).pressable(onFav), contentAlignment = Alignment.Center) {
            Icon(if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, null, tint = if (fav) style.accent2 else style.textDim, modifier = Modifier.size(21.dp))
        }
        if (t.source == TrackSource.YANDEX) {
            Box(Modifier.size(38.dp).pressable(onLike), contentAlignment = Alignment.Center) {
                Icon(if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = if (liked) style.accent else style.textDim, modifier = Modifier.size(21.dp))
            }
        }
    }
}

/** Small "sort" button with a menu (date / title / artist / duration). */
@Composable
fun SortButton(mode: SortMode, onMode: (SortMode) -> Unit, text: Color, accent: Color, background: Color) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(background).pressable({ open = true }).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            @Suppress("DEPRECATION")
            Icon(Icons.Rounded.Sort, null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text(mode.title, color = text, style = MaterialTheme.typography.labelMedium)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            SortMode.entries.forEach { m ->
                DropdownMenuItem(
                    text = { Text(m.title, color = if (m == mode) accent else MaterialTheme.colorScheme.onSurface) },
                    onClick = { open = false; onMode(m) },
                )
            }
        }
    }
}
