package com.cyn.music.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.cyn.music.model.Song

/** Thumbnail YouTube diperbesar 1,36x agar bar hitam 4:3 terpotong. */
@Composable
fun Cover(song: Song, modifier: Modifier, corner: Dp = 14.dp) {
    val zoom = if ("i.ytimg.com" in song.art) 1.36f else 1f
    Box(modifier.clip(RoundedCornerShape(corner)).background(Color(0xFF232733)).clipToBounds(), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(.25f))
        AsyncImage(song.art, null, Modifier.fillMaxSize().graphicsLayer { scaleX = zoom; scaleY = zoom }, contentScale = ContentScale.Crop)
    }
}
