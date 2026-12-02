package com.davoa.musiccollision.ui.features

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.PlaybackUi
import com.davoa.musiccollision.SearchHit
import com.davoa.musiccollision.SearchSource
import com.davoa.musiccollision.SearchUi
import com.davoa.musiccollision.data.TrackSource
import com.davoa.musiccollision.ui.components.EqualizerBars
import com.davoa.musiccollision.ui.components.SourceEmblem
import com.davoa.musiccollision.ui.components.pressable
import com.davoa.musiccollision.ui.components.rememberCover

/** Search in Yandex Music or through a Telegram inline bot (like typing "@DeezLoadApp song" in Telegram). */
@Composable
fun SearchScreen(
    state: SearchUi,
    style: FeatureStyle,
    covers: Map<String, String>,
    playback: PlaybackUi,
    favorites: Set<String>,
    likedKeys: Set<String>,
    hasYandex: Boolean,
    onQuery: (String) -> Unit,
    onSubmit: () -> Unit,
    onSource: (SearchSource) -> Unit,
    onBot: (String) -> Unit,
    onPlay: (SearchHit) -> Unit,
    onSave: (SearchHit) -> Unit,
    onToggleFavorite: (SearchHit) -> Unit,
    onToggleLike: (SearchHit) -> Unit,
    header: @Composable () -> Unit,
) {
    val focus = LocalFocusManager.current
    var editBot by remember { mutableStateOf(false) }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = style.card,
        unfocusedContainerColor = style.card,
        focusedBorderColor = style.accent,
        unfocusedBorderColor = style.card,
        focusedTextColor = style.text,
        unfocusedTextColor = style.text,
        cursorColor = style.accent,
        focusedPlaceholderColor = style.textDim,
        unfocusedPlaceholderColor = style.textDim,
        focusedLabelColor = style.accent,
        unfocusedLabelColor = style.textDim,
    )

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        header()
        Spacer(Modifier.height(8.dp))
        // source switch
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(50)).background(style.card).padding(4.dp),
        ) {
            SearchSource.entries.forEach { src ->
                val selected = src == state.source
                val bg by animateColorAsState(if (selected) style.accent else style.card, label = "srcBg")
                Row(
                    Modifier.weight(1f).clip(RoundedCornerShape(50)).background(bg).pressable({ onSource(src) }).padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SourceEmblem(if (src == SearchSource.YANDEX) TrackSource.YANDEX else TrackSource.TELEGRAM, 16.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(src.title, color = if (selected) style.onAccent else style.text, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val pane = state.current
        val isTg = state.source == SearchSource.TELEGRAM
        // each source keeps its own scroll position (text/results live in the ViewModel per source)
        val yandexList = androidx.compose.foundation.lazy.rememberLazyListState()
        val telegramList = androidx.compose.foundation.lazy.rememberLazyListState()
        val listState = if (isTg) telegramList else yandexList
        OutlinedTextField(
            value = pane.query,
            onValueChange = onQuery,
            placeholder = {
                Text(if (isTg) "название или исполнитель" else "Трек или исполнитель в Яндексе")
            },
            prefix = if (isTg) {
                { Text("@${state.bot} ", color = style.accent) }
            } else null,
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = style.accent) },
            trailingIcon = if (pane.query.isNotEmpty()) {
                { Icon(Icons.Rounded.Close, null, tint = style.textDim, modifier = Modifier.pressable({ onQuery("") })) }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); onSubmit() }),
            modifier = Modifier.fillMaxWidth(),
            colors = fieldColors,
        )
        if (state.source == SearchSource.TELEGRAM) {
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Через бота @${state.bot}", color = style.textDim, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (editBot) "готово" else "сменить",
                    color = style.accent,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.pressable({ editBot = !editBot }),
                )
            }
            if (editBot) {
                var bot by remember { mutableStateOf(state.bot) }
                OutlinedTextField(
                    value = bot,
                    onValueChange = { bot = it; onBot(it) },
                    label = { Text("Username inline-бота") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    colors = fieldColors,
                )
            }
        }
        if (state.source == SearchSource.YANDEX && !hasYandex) {
            Text("Чтобы искать в Яндекс Музыке, войди в Яндекс в настройках.", color = style.textDim, modifier = Modifier.padding(vertical = 16.dp))
        }
        if (pane.loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp), color = style.accent, trackColor = style.card)
        }
        pane.message?.let {
            Text(it, color = style.textDim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
        }
        LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(vertical = 8.dp)) {
            items(pane.results, key = { it.track.key }) { hit ->
                HitRow(
                    hit = hit,
                    style = style,
                    coverPath = covers[hit.track.key],
                    isCurrent = playback.track?.key == hit.track.key,
                    isPlaying = playback.isPlaying,
                    isFavorite = hit.track.key in favorites,
                    isLiked = hit.track.key in likedKeys,
                    onPlay = { onPlay(hit) },
                    onSave = { onSave(hit) },
                    onFavorite = { onToggleFavorite(hit) },
                    onLike = { onToggleLike(hit) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun HitRow(
    hit: SearchHit,
    style: FeatureStyle,
    coverPath: String?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    isLiked: Boolean,
    onPlay: () -> Unit,
    onSave: () -> Unit,
    onFavorite: () -> Unit,
    onLike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cover = rememberCover(coverPath)
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).pressable(onPlay).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(50.dp).clip(RoundedCornerShape(6.dp)).background(style.card), contentAlignment = Alignment.Center) {
            if (cover != null) Image(cover, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(Icons.Rounded.MusicNote, null, tint = style.textDim)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    EqualizerBars(isPlaying, color = style.accent, height = 12.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text(hit.track.title, color = if (isCurrent) style.accent else style.text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                SourceEmblem(hit.track.source, 12.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    listOfNotNull(hit.subtitle.ifBlank { null }, hit.track.durationText.takeIf { hit.track.durationSec > 0 }).joinToString(" · ")
                        .ifBlank { if (hit.playable) "" else "бот пришлёт трек" },
                    color = style.textDim,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (hit.playable) {
            IconTap(if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, if (isFavorite) style.accent2 else style.textDim, onFavorite)
        }
        when (hit.track.source) {
            TrackSource.YANDEX -> IconTap(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (isLiked) style.accent else style.textDim, onLike)
            TrackSource.TELEGRAM -> IconTap(if (hit.playable) Icons.Rounded.Download else Icons.Rounded.Send, style.textDim, if (hit.playable) onSave else onPlay)
        }
    }
}

@Composable
private fun IconTap(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(Modifier.size(40.dp).pressable(onClick), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
    }
}
