package com.cynmusic.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

enum class PlayerLayout(val label: String) {
    TEGAK("Tegak"),
    KLASIK("Klasik"),
    KARTU_KACA("Kartu Kaca")
}

enum class PlayerBackdrop(val label: String) {
    KABUT_SAMPUL("Kabut sampul"),
    WARNA_POLOS("Warna polos")
}

enum class LyricStyle(val label: String) {
    BARIS("Baris"),
    CHAT("Chat")
}

enum class LyricAlign(val label: String) {
    KIRI("Rata kiri"),
    TENGAH("Di tengah"),
    KANAN("Rata kanan")
}

object CynColors {
    val Bg = Color(0xFF07090C)
    val Card = Color(0xFF14171B)
    val CardElevated = Color(0xFF1B1F25)
    val PillDark = Color(0xFF23272E)
    val Hairline = Color(0x14FFFFFF)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9EA6B2)
    val TextMuted = Color(0xFF6B7380)
    val FlameOrange = Color(0xFFFF8C24)
    val FlamePurple = Color(0xFFA855F7)
    val FlameBlue = Color(0xFF3B82F6)
    val RedCard = Color(0xFFFF2D2D)
    val PinkStory = Color(0xFFFF2D85)
    val BlueStory = Color(0xFF1B3DE8)
}

object CynIcons {
    @Composable
    fun FlameIcon(color: Color, active: Boolean, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width
            val h = size.height
            val p = Path().apply {
                moveTo(w * 0.50f, h * 0.06f)
                cubicTo(w * 0.62f, h * 0.25f, w * 0.88f, h * 0.36f, w * 0.84f, h * 0.64f)
                cubicTo(w * 0.82f, h * 0.84f, w * 0.67f, h * 0.96f, w * 0.50f, h * 0.96f)
                cubicTo(w * 0.31f, h * 0.96f, w * 0.16f, h * 0.83f, w * 0.16f, h * 0.63f)
                cubicTo(w * 0.16f, h * 0.45f, w * 0.30f, h * 0.36f, w * 0.35f, h * 0.28f)
                cubicTo(w * 0.40f, h * 0.37f, w * 0.43f, h * 0.40f, w * 0.45f, h * 0.39f)
                cubicTo(w * 0.43f, h * 0.24f, w * 0.47f, h * 0.12f, w * 0.50f, h * 0.06f)
                close()
            }
            if (active) {
                drawPath(
                    path = p,
                    brush = Brush.verticalGradient(
                        listOf(color.copy(alpha = 0.95f), color, color.copy(alpha = 0.72f))
                    )
                )
                val inner = Path().apply {
                    moveTo(w * 0.50f, h * 0.44f)
                    cubicTo(w * 0.60f, h * 0.58f, w * 0.68f, h * 0.66f, w * 0.65f, h * 0.80f)
                    cubicTo(w * 0.62f, h * 0.90f, w * 0.56f, h * 0.93f, w * 0.50f, h * 0.93f)
                    cubicTo(w * 0.41f, h * 0.93f, w * 0.35f, h * 0.86f, w * 0.35f, h * 0.77f)
                    cubicTo(w * 0.35f, h * 0.64f, w * 0.44f, h * 0.56f, w * 0.50f, h * 0.44f)
                    close()
                }
                drawPath(inner, color = Color.White.copy(alpha = 0.55f))
            } else {
                drawPath(p, color = Color(0xFF4B525E))
                val inner = Path().apply {
                    moveTo(w * 0.50f, h * 0.48f)
                    cubicTo(w * 0.59f, h * 0.60f, w * 0.64f, h * 0.69f, w * 0.62f, h * 0.81f)
                    cubicTo(w * 0.60f, h * 0.89f, w * 0.55f, h * 0.92f, w * 0.50f, h * 0.92f)
                    cubicTo(w * 0.42f, h * 0.92f, w * 0.38f, h * 0.85f, w * 0.38f, h * 0.77f)
                    cubicTo(w * 0.38f, h * 0.66f, w * 0.45f, h * 0.58f, w * 0.50f, h * 0.48f)
                    close()
                }
                drawPath(inner, color = Color(0xFF6B7380))
            }
        }
    }

    @Composable
    fun ShuffleIcon(tint: Color, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.095f
            val p1 = Path().apply {
                moveTo(w * 0.12f, h * 0.28f)
                lineTo(w * 0.34f, h * 0.28f)
                lineTo(w * 0.66f, h * 0.72f)
                lineTo(w * 0.86f, h * 0.72f)
            }
            val p2 = Path().apply {
                moveTo(w * 0.12f, h * 0.72f)
                lineTo(w * 0.34f, h * 0.72f)
                lineTo(w * 0.45f, h * 0.57f)
            }
            val p3 = Path().apply {
                moveTo(w * 0.55f, h * 0.43f)
                lineTo(w * 0.66f, h * 0.28f)
                lineTo(w * 0.86f, h * 0.28f)
            }
            drawPath(p1, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p2, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p3, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(tint, Offset(w * 0.74f, h * 0.16f), Offset(w * 0.88f, h * 0.28f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.74f, h * 0.40f), Offset(w * 0.88f, h * 0.28f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.74f, h * 0.60f), Offset(w * 0.88f, h * 0.72f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.74f, h * 0.84f), Offset(w * 0.88f, h * 0.72f), sw, StrokeCap.Round)
        }
    }

    @Composable
    fun RepeatIcon(tint: Color, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.095f
            val p = Path().apply {
                moveTo(w * 0.18f, h * 0.42f)
                lineTo(w * 0.18f, h * 0.30f)
                lineTo(w * 0.80f, h * 0.30f)
            }
            val p2 = Path().apply {
                moveTo(w * 0.82f, h * 0.58f)
                lineTo(w * 0.82f, h * 0.70f)
                lineTo(w * 0.20f, h * 0.70f)
            }
            drawPath(p, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p2, tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawLine(tint, Offset(w * 0.69f, h * 0.18f), Offset(w * 0.82f, h * 0.30f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.69f, h * 0.42f), Offset(w * 0.82f, h * 0.30f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.31f, h * 0.58f), Offset(w * 0.18f, h * 0.70f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.31f, h * 0.82f), Offset(w * 0.18f, h * 0.70f), sw, StrokeCap.Round)
        }
    }

    @Composable
    fun HomeNavIcon(tint: Color, filled: Boolean, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val p = Path().apply {
                moveTo(w * 0.16f, h * 0.46f)
                lineTo(w * 0.50f, h * 0.16f)
                lineTo(w * 0.84f, h * 0.46f)
                lineTo(w * 0.84f, h * 0.86f)
                lineTo(w * 0.59f, h * 0.86f)
                lineTo(w * 0.59f, h * 0.60f)
                lineTo(w * 0.41f, h * 0.60f)
                lineTo(w * 0.41f, h * 0.86f)
                lineTo(w * 0.16f, h * 0.86f)
                close()
            }
            if (filled) drawPath(p, tint) else drawPath(p, tint, style = Stroke(w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }

    @Composable
    fun LibraryNavIcon(tint: Color, filled: Boolean, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.085f
            if (filled) {
                drawRoundRect(tint, Offset(w * 0.24f, h * 0.14f), Size(w * 0.62f, h * 0.62f), CornerRadius(w * 0.1f, w * 0.1f))
                drawPath(
                    Path().apply {
                        moveTo(w * 0.12f, h * 0.30f); lineTo(w * 0.12f, h * 0.86f); lineTo(w * 0.68f, h * 0.86f)
                    },
                    tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            } else {
                drawRoundRect(tint, Offset(w * 0.25f, h * 0.15f), Size(w * 0.60f, h * 0.60f), CornerRadius(w * 0.1f, w * 0.1f), style = Stroke(sw))
                drawPath(
                    Path().apply {
                        moveTo(w * 0.12f, h * 0.30f); lineTo(w * 0.12f, h * 0.86f); lineTo(w * 0.68f, h * 0.86f)
                    },
                    tint, style = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            val noteColor = if (filled) Color(0xFF0A0C10) else tint
            drawLine(noteColor, Offset(w * 0.56f, h * 0.30f), Offset(w * 0.56f, h * 0.54f), sw * 0.8f, StrokeCap.Round)
            drawCircle(noteColor, w * 0.08f, Offset(w * 0.49f, h * 0.54f))
        }
    }

    @Composable
    fun PersonNavIcon(tint: Color, filled: Boolean, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.085f
            if (filled) {
                drawCircle(tint, w * 0.17f, Offset(w * 0.50f, h * 0.32f))
                drawArc(tint, 180f, 180f, true, Offset(w * 0.18f, h * 0.56f), Size(w * 0.64f, h * 0.56f))
            } else {
                drawCircle(tint, w * 0.16f, Offset(w * 0.50f, h * 0.32f), style = Stroke(sw))
                drawArc(tint, 180f, 180f, false, Offset(w * 0.18f, h * 0.56f), Size(w * 0.64f, h * 0.56f), style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
    }

    @Composable
    fun SearchNavIcon(tint: Color, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.09f
            drawCircle(tint, w * 0.27f, Offset(w * 0.44f, h * 0.44f), style = Stroke(sw))
            drawLine(tint, Offset(w * 0.64f, h * 0.64f), Offset(w * 0.84f, h * 0.84f), sw, StrokeCap.Round)
        }
    }

    @Composable
    fun EqualizerIcon(tint: Color, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.085f
            listOf(0.24f to 0.36f, 0.50f to 0.66f, 0.76f to 0.42f).forEach { (x, y) ->
                drawLine(tint, Offset(w * x, h * 0.16f), Offset(w * x, h * 0.84f), sw, StrokeCap.Round)
                drawCircle(Color(0xFF14171B), w * 0.10f, Offset(w * x, h * y))
                drawCircle(tint, w * 0.10f, Offset(w * x, h * y), style = Stroke(sw * 0.9f))
            }
        }
    }

    @Composable
    fun VolumeIcon(tint: Color, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val p = Path().apply {
                moveTo(w * 0.15f, h * 0.38f)
                lineTo(w * 0.36f, h * 0.38f)
                lineTo(w * 0.58f, h * 0.20f)
                lineTo(w * 0.58f, h * 0.80f)
                lineTo(w * 0.36f, h * 0.62f)
                lineTo(w * 0.15f, h * 0.62f)
                close()
            }
            drawPath(p, tint)
            drawArc(tint, -45f, 90f, false, Offset(w * 0.52f, h * 0.30f), Size(w * 0.30f, h * 0.40f), style = Stroke(w * 0.085f, cap = StrokeCap.Round))
        }
    }

    @Composable
    fun CastIcon(tint: Color, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.085f
            drawRoundRect(tint, Offset(w * 0.28f, h * 0.12f), Size(w * 0.44f, h * 0.76f), CornerRadius(w * 0.09f, w * 0.09f), style = Stroke(sw))
            drawCircle(tint, w * 0.10f, Offset(w * 0.50f, h * 0.58f), style = Stroke(sw * 0.85f))
            drawCircle(tint, w * 0.04f, Offset(w * 0.50f, h * 0.32f))
        }
    }

    @Composable
    fun LyricsIcon(tint: Color, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.085f
            drawRoundRect(tint, Offset(w * 0.14f, h * 0.16f), Size(w * 0.72f, h * 0.68f), CornerRadius(w * 0.14f, w * 0.14f), style = Stroke(sw))
            drawLine(tint, Offset(w * 0.30f, h * 0.38f), Offset(w * 0.70f, h * 0.38f), sw * 0.85f, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.30f, h * 0.56f), Offset(w * 0.56f, h * 0.56f), sw * 0.85f, StrokeCap.Round)
        }
    }

    @Composable
    fun HistoryIcon(tint: Color, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.09f
            drawArc(tint, 40f, 290f, false, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), style = Stroke(sw, cap = StrokeCap.Round))
            drawLine(tint, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.52f), sw, StrokeCap.Round)
            drawLine(tint, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.66f, h * 0.62f), sw, StrokeCap.Round)
        }
    }

    @Composable
    fun DownloadIcon(tint: Color, modifier: Modifier = Modifier) {
        Canvas(modifier = modifier) {
            val w = size.width; val h = size.height
            val sw = w * 0.09f
            drawRoundRect(tint, Offset(w * 0.24f, h * 0.12f), Size(w * 0.52f, h * 0.76f), CornerRadius(w * 0.10f, w * 0.10f), style = Stroke(sw))
            drawCircle(tint, w * 0.045f, Offset(w * 0.50f, h * 0.72f))
        }
    }
}

@Composable
fun FairyLightsBar(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "lights")
    val pulse by inf.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "pulse"
    )
    Canvas(modifier = modifier.fillMaxWidth().height(34.dp)) {
        val w = size.width
        val path = Path().apply {
            moveTo(0f, 8f)
            val segments = 5
            val segW = w / segments
            for (i in 0 until segments) {
                val x0 = i * segW
                quadraticTo(x0 + segW * 0.5f, 26f, x0 + segW, 8f)
            }
        }
        drawPath(path, Color(0xFF39414C), style = Stroke(width = 2.2f))
        val bulbColors = listOf(
            Color(0xFFFFD166), Color(0xFFEF476F), Color(0xFF06D6A0),
            Color(0xFF4CC9F0), Color(0xFFFFB703)
        )
        val count = 14
        for (i in 0 until count) {
            val t = (i + 0.5f) / count
            val x = t * w
            val wave = sin(t * 5f * PI).toFloat()
            val y = 10f + kotlin.math.abs(wave) * 10f + 5f
            val c = bulbColors[i % bulbColors.size]
            val alpha = if (i % 2 == 0) pulse else 1.55f - pulse
            drawCircle(c.copy(alpha = 0.24f * alpha.coerceIn(0.4f, 1f)), radius = 14f, center = Offset(x, y))
            drawCircle(c.copy(alpha = 0.92f), radius = 4.5f, center = Offset(x, y))
        }
    }
}

@Composable
fun CroppedThumb(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF1F242B))
            .clipToBounds()
    ) {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.36f
                    scaleY = 1.36f
                }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MiniPlayerCapsule(
    track: Track,
    isPlaying: Boolean,
    isLiked: Boolean,
    progress: Float,
    hazeState: HazeState,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onToggleLike: () -> Unit,
    onTap: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var totalDrag by remember { mutableFloatStateOf(0f) }
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(62.dp)
            .clip(shape)
            .hazeEffect(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = Color(0xFF11151B),
                    tint = HazeTint(Color(0xAA171B22)),
                    blurRadius = 24.dp,
                    noiseFactor = 0.04f
                )
            )
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f))
                ),
                shape = shape
            )
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() })
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = {
                        totalDrag = 0f
                        onDragStart()
                    },
                    onVerticalDrag = { _, dragAmount ->
                        totalDrag += dragAmount
                        onDragDelta(dragAmount)
                    },
                    onDragEnd = { onDragEnd(totalDrag) },
                    onDragCancel = { onDragEnd(totalDrag) }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CroppedThumb(
                url = track.thumbnailUrl,
                contentDescription = track.title,
                cornerRadius = 10.dp,
                modifier = Modifier.size(44.dp)
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                )
                Text(
                    text = track.artist,
                    color = CynColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleLike),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Suka",
                    tint = if (isLiked) Color(0xFFFF4D6D) else Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Putar",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onNext),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Berikutnya",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        // Subtle hairline progress bar at bottom edge
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(2.dp)
                .background(Color.White.copy(alpha = 0.55f))
        )
    }
}

@Composable
fun LiquidGlassDockRow(
    selectedTab: Int,
    hazeState: HazeState,
    onSelectTab: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(selectedTab.toFloat()) }
    LaunchedEffect(selectedTab, dragging) {
        if (!dragging) dragFraction = selectedTab.toFloat()
    }
    val smoothTab by animateFloatAsState(
        targetValue = if (dragging) dragFraction else selectedTab.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "dockTab"
    )

    val pillShape = RoundedCornerShape(32.dp)
    val glassStyle = HazeStyle(
        backgroundColor = Color(0xFF0E1217),
        tint = HazeTint(Color(0x9E14181F)),
        blurRadius = 26.dp,
        noiseFactor = 0.05f
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(pillShape)
                .hazeEffect(state = hazeState, style = glassStyle)
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color(0x554CC9F0),
                            Color(0x44F72585),
                            Color.White.copy(alpha = 0.14f)
                        )
                    ),
                    shape = pillShape
                )
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragging = true
                            dragFraction = selectedTab.toFloat()
                        },
                        onHorizontalDrag = { _, dx ->
                            val stepPx = (size.width / 3f).coerceAtLeast(1f)
                            dragFraction = (dragFraction + dx / stepPx).coerceIn(0f, 2f)
                        },
                        onDragEnd = {
                            val target = dragFraction.roundToInt().coerceIn(0, 2)
                            dragging = false
                            onSelectTab(target)
                        },
                        onDragCancel = {
                            dragging = false
                        }
                    )
                }
        ) {
            val slotW = maxWidth / 3f
            val thumbOffset by animateDpAsState(
                targetValue = slotW * smoothTab,
                animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
                label = "thumb"
            )
            // Active liquid lens pill with subtle prismatic edge
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .offset(x = thumbOffset)
                    .width(slotW - 8.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.22f),
                                Color.White.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.sweepGradient(
                            listOf(
                                Color.White.copy(alpha = 0.45f),
                                Color(0x8838BDF8),
                                Color(0x66C084FC),
                                Color(0x77FB7185),
                                Color(0x66FDE047),
                                Color.White.copy(alpha = 0.45f)
                            )
                        ),
                        shape = RoundedCornerShape(28.dp)
                    )
            )
            Row(modifier = Modifier.fillMaxSize()) {
                val tabs = listOf(0, 1, 2)
                tabs.forEach { idx ->
                    val active = idx == selectedTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable { onSelectTab(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        val tint = if (active) Color.White else Color.White.copy(alpha = 0.72f)
                        when (idx) {
                            0 -> CynIcons.HomeNavIcon(tint, active, Modifier.size(22.dp))
                            1 -> CynIcons.LibraryNavIcon(tint, active, Modifier.size(22.dp))
                            else -> CynIcons.PersonNavIcon(tint, active, Modifier.size(22.dp))
                        }
                    }
                }
            }
        }

        // Detached circular Cari button
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .hazeEffect(state = hazeState, style = glassStyle)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))
                    ),
                    shape = CircleShape
                )
                .clickable(onClick = onOpenSearch),
            contentAlignment = Alignment.Center
        ) {
            CynIcons.SearchNavIcon(Color.White, Modifier.size(22.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FullPlayerOverlay(
    track: Track?,
    nextTrack: Track?,
    queue: List<Track>,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isLiked: Boolean,
    positionMs: Long,
    durationMs: Long,
    codecLabel: String,
    volume: Float,
    shuffleOn: Boolean,
    repeatOn: Boolean,
    lyrics: List<LyricLine>,
    lyricsLoading: Boolean,
    layout: PlayerLayout,
    backdrop: PlayerBackdrop,
    lyricStyle: LyricStyle,
    lyricAlign: LyricAlign,
    showCoverLyrics: Boolean,
    sleepMinutes: Int?,
    eqPreset: String,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleLike: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectTrack: (Track) -> Unit,
    onChangeLayout: (PlayerLayout) -> Unit,
    onChangeBackdrop: (PlayerBackdrop) -> Unit,
    onChangeLyricStyle: (LyricStyle) -> Unit,
    onChangeSleepMinutes: (Int?) -> Unit,
    onChangeEqPreset: (String) -> Unit,
    onReloadLyrics: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: (Float) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (track == null) return
    var showLyrics by remember { mutableStateOf(false) }
    var mediaMode by remember { mutableStateOf(0) } // 0 = Audio, 1 = Video
    var showSheet by remember { mutableStateOf<String?>(null) } // "layout", "eq", "queue", "menu", "timer"
    var dragSum by remember { mutableFloatStateOf(0f) }

    val activeLyricIndex = remember(lyrics, positionMs) {
        if (lyrics.isEmpty()) -1
        else lyrics.indexOfLast { it.timeMs <= positionMs + 300 }.coerceAtLeast(0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0D))
            // Block ALL tap bleed-through to Beranda/dock underneath
            .pointerInput(Unit) { detectTapGestures { } }
    ) {
        // Full-bleed blurred album backdrop (Kabut sampul)
        if (backdrop == PlayerBackdrop.KABUT_SAMPUL) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { scaleX = 1.6f; scaleY = 1.6f; alpha = 0.58f }
                    .blur(64.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x55000000),
                                Color(0xAA090B0E),
                                Color(0xEE08090C)
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1D2025), Color(0xFF0A0C0F))
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // Top Header (draggable downward to dismiss)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { dragSum = 0f },
                            onVerticalDrag = { _, dy ->
                                dragSum += dy
                                onDragDelta(dy)
                            },
                            onDragEnd = { onDragEnd(dragSum) },
                            onDragCancel = { onDragEnd(dragSum) }
                        )
                    }
            ) {
                Text(
                    text = "Lagu sekarang",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
                // Grab handle
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .width(38.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.42f))
                )
                // Frosted 3-icon capsule (Cast, Share, More)
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .height(38.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).clickable { showSheet = "eq" },
                        contentAlignment = Alignment.Center
                    ) { CynIcons.CastIcon(Color.White, Modifier.size(17.dp)) }
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).clickable { showSheet = "layout" },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.Share, "Tampilan", tint = Color.White, modifier = Modifier.size(17.dp)) }
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape).clickable { showSheet = "menu" },
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Rounded.MoreVert, "Menu", tint = Color.White, modifier = Modifier.size(18.dp)) }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Main Visual Area: Artwork or Synced Lyrics
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                if (!showLyrics) {
                    when (layout) {
                        PlayerLayout.TEGAK -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.92f)
                                    .clip(RoundedCornerShape(24.dp))
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures(
                                            onDragStart = { dragSum = 0f },
                                            onVerticalDrag = { _, dy -> dragSum += dy; onDragDelta(dy) },
                                            onDragEnd = { onDragEnd(dragSum) },
                                            onDragCancel = { onDragEnd(dragSum) }
                                        )
                                    }
                            ) {
                                CroppedThumb(
                                    url = track.thumbnailUrl,
                                    contentDescription = track.title,
                                    cornerRadius = 24.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (showCoverLyrics && activeLyricIndex >= 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .padding(horizontal = 24.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(Color.Black.copy(alpha = 0.56f))
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = lyrics[activeLyricIndex].text,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                        PlayerLayout.KLASIK -> {
                            CroppedThumb(
                                url = track.thumbnailUrl,
                                contentDescription = track.title,
                                cornerRadius = 20.dp,
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .aspectRatio(1f)
                            )
                        }
                        PlayerLayout.KARTU_KACA -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Color.White.copy(alpha = 0.10f))
                                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(26.dp))
                                    .padding(18.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                    CroppedThumb(
                                        url = track.thumbnailUrl,
                                        contentDescription = track.title,
                                        cornerRadius = 18.dp,
                                        modifier = Modifier.fillMaxWidth(0.76f).aspectRatio(1f)
                                    )
                                    if (activeLyricIndex >= 0) {
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = lyrics[activeLyricIndex].text,
                                            color = Color.White.copy(alpha = 0.92f),
                                            fontSize = 14.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Synced Lyrics panel (stops touch propagation)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.Black.copy(alpha = 0.34f))
                            .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(22.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .pointerInput(Unit) { detectTapGestures { } }
                    ) {
                        when {
                            lyricsLoading -> {
                                Text("Mencari lirik...", color = CynColors.TextSecondary, fontSize = 15.sp, modifier = Modifier.align(Alignment.Center))
                            }
                            lyrics.isEmpty() -> {
                                Column(
                                    modifier = Modifier.align(Alignment.Center),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Lagu ini belum punya lirik", color = CynColors.TextSecondary, fontSize = 15.sp)
                                    Spacer(Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .clickable(onClick = onReloadLyrics)
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Cari lagi", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                            else -> {
                                val listState = rememberLazyListState()
                                LaunchedEffect(activeLyricIndex) {
                                    if (activeLyricIndex >= 0) {
                                        listState.animateScrollToItem((activeLyricIndex - 2).coerceAtLeast(0))
                                    }
                                }
                                val align = when (lyricAlign) {
                                    LyricAlign.KIRI -> TextAlign.Start
                                    LyricAlign.TENGAH -> TextAlign.Center
                                    LyricAlign.KANAN -> TextAlign.End
                                }
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(lyrics) { i, line ->
                                        val isCurrent = i == activeLyricIndex
                                        if (lyricStyle == LyricStyle.CHAT) {
                                            val endSide = i % 2 == 1
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = if (endSide) Arrangement.End else Arrangement.Start
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(18.dp))
                                                        .background(
                                                            if (isCurrent) Color.White.copy(alpha = 0.24f)
                                                            else Color.White.copy(alpha = 0.08f)
                                                        )
                                                        .clickable { onSeekTo(line.timeMs) }
                                                        .padding(horizontal = 14.dp, vertical = 9.dp)
                                                ) {
                                                    Text(
                                                        text = line.text,
                                                        color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.56f),
                                                        fontSize = if (isCurrent) 17.sp else 15.sp,
                                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                }
                                            }
                                        } else {
                                            Text(
                                                text = line.text,
                                                color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.42f),
                                                fontSize = if (isCurrent) 22.sp else 18.sp,
                                                fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                textAlign = align,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onSeekTo(line.timeMs) }
                                                    .padding(vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Audio | Video pill toggle (exact Auvalys style)
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .height(36.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                    .padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Audio", "Video").forEachIndexed { idx, label ->
                    val sel = mediaMode == idx
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (sel) Color.White.copy(alpha = 0.24f) else Color.Transparent)
                            .clickable { mediaMode = idx }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (sel) Color.White else Color.White.copy(alpha = 0.65f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Title + Artist + Heart circle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                    )
                    Text(
                        text = track.artist,
                        color = CynColors.TextSecondary,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .clickable(onClick = onToggleLike),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Suka",
                        tint = if (isLiked) Color(0xFFFF4D6D) else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Progress Slider + Codec Badge
            val safeDuration = durationMs.coerceAtLeast(1000L)
            Slider(
                value = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f),
                onValueChange = { onSeekTo((it * safeDuration).toLong()) },
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = Color.White,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier.fillMaxWidth().height(26.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatTime((positionMs / 1000L).toInt()), color = CynColors.TextSecondary, fontSize = 11.sp)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isBuffering) "Memuat audio..." else codecLabel,
                        color = Color.White.copy(alpha = 0.88f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                val rem = ((safeDuration - positionMs).coerceAtLeast(0L) / 1000L).toInt()
                Text("-${formatTime(rem)}", color = CynColors.TextSecondary, fontSize = 11.sp)
            }

            Spacer(Modifier.height(10.dp))

            // Transport Controls: Lirik | Prev | Play/Pause | Next | EQ
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(if (showLyrics) Color.White.copy(alpha = 0.20f) else Color.Transparent)
                        .clickable { showLyrics = !showLyrics },
                    contentAlignment = Alignment.Center
                ) { CynIcons.LyricsIcon(Color.White, Modifier.size(23.dp)) }

                Box(
                    modifier = Modifier.size(54.dp).clip(CircleShape).clickable(onClick = onPrev),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.SkipPrevious, "Sebelumnya", tint = Color.White, modifier = Modifier.size(34.dp)) }

                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Putar",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Box(
                    modifier = Modifier.size(54.dp).clip(CircleShape).clickable(onClick = onNext),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Rounded.SkipNext, "Berikutnya", tint = Color.White, modifier = Modifier.size(34.dp)) }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .clickable { showSheet = "eq" },
                    contentAlignment = Alignment.Center
                ) { CynIcons.EqualizerIcon(Color.White, Modifier.size(22.dp)) }
            }

            Spacer(Modifier.height(6.dp))

            // Volume slider row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CynIcons.VolumeIcon(Color.White.copy(alpha = 0.65f), Modifier.size(16.dp))
                Slider(
                    value = volume.coerceIn(0f, 1f),
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp).height(24.dp)
                )
                CynIcons.VolumeIcon(Color.White, Modifier.size(19.dp))
            }

            Spacer(Modifier.height(8.dp))

            // Bottom "Setelah ini" card (matches Auvalys exact footer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                    .clickable { showSheet = "queue" }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (nextTrack != null) {
                    CroppedThumb(
                        url = nextTrack.thumbnailUrl,
                        contentDescription = null,
                        cornerRadius = 8.dp,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Setelah ini", color = CynColors.TextSecondary, fontSize = 10.sp)
                        Text(
                            text = nextTrack.title,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text("Antrean (${queue.size} lagu)", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                }
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onToggleShuffle),
                    contentAlignment = Alignment.Center
                ) { CynIcons.ShuffleIcon(if (shuffleOn) Color.White else Color.White.copy(alpha = 0.45f), Modifier.size(18.dp)) }
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onToggleRepeat),
                    contentAlignment = Alignment.Center
                ) { CynIcons.RepeatIcon(if (repeatOn) Color.White else Color.White.copy(alpha = 0.45f), Modifier.size(18.dp)) }
            }

            Spacer(Modifier.height(10.dp))
        }

        // Bottom Sheets inside Full Player (touch blocked!)
        AnimatedVisibility(
            visible = showSheet != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .pointerInput(Unit) { detectTapGestures { showSheet = null } }
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(Color(0xFF14171B))
                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .pointerInput(Unit) { detectTapGestures { } }
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (showSheet) {
                                "layout" -> "Tampilan pemutar"
                                "eq" -> "Equalizer & Suara"
                                "queue" -> "Antrean (${queue.size})"
                                "timer" -> "Timer tidur"
                                else -> track.title
                            },
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Tutup",
                            tint = CynColors.TextSecondary,
                            modifier = Modifier.size(24.dp).clickable { showSheet = null }
                        )
                    }
                    Spacer(Modifier.height(16.dp))

                    when (showSheet) {
                        "layout" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PlayerLayout.entries.forEach { item ->
                                    val sel = item == layout
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (sel) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f))
                                            .border(
                                                if (sel) 1.5.dp else 0.8.dp,
                                                if (sel) Color.White else Color.White.copy(alpha = 0.12f),
                                                RoundedCornerShape(16.dp)
                                            )
                                            .clickable { onChangeLayout(item) }
                                            .padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(64.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF232830)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(item.label.take(1), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(item.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        if (sel) {
                                            Spacer(Modifier.height(4.dp))
                                            Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(18.dp))
                            Text("Latar pemutar", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(Color(0xFF23272E))
                                    .padding(4.dp)
                            ) {
                                PlayerBackdrop.entries.forEach { b ->
                                    val sel = b == backdrop
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(if (sel) Color(0xFF393F4A) else Color.Transparent)
                                            .clickable { onChangeBackdrop(b) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(b.label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }

                        "eq" -> {
                            val presets = listOf("Asli", "Bass tebal", "Jernih", "Lirih", "Konser", "Lo-fi")
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                presets.chunked(3).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        row.forEach { p ->
                                            val sel = p == eqPreset
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (sel) Color.White else CynColors.PillDark)
                                                    .clickable { onChangeEqPreset(p) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(p, color = if (sel) Color.Black else Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "timer" -> {
                            val opts = listOf(null to "Mati", 15 to "15 menit", 30 to "30 menit", 60 to "60 menit")
                            opts.forEach { (mins, label) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onChangeSleepMinutes(mins); showSheet = null }
                                        .padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, color = Color.White, fontSize = 15.sp)
                                    if (sleepMinutes == mins) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        "queue" -> {
                            LazyColumn(modifier = Modifier.height(260.dp)) {
                                itemsIndexed(queue) { _, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectTrack(item); showSheet = null }
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CroppedThumb(item.thumbnailUrl, null, cornerRadius = 8.dp, modifier = Modifier.size(44.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, color = if (item.id == track.id) Color(0xFF38BDF8) else Color.White, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(item.artist, color = CynColors.TextSecondary, fontSize = 12.sp, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            listOf(
                                "Tampilan pemutar" to "layout",
                                "Atur suara & Equalizer" to "eq",
                                "Timer tidur" + (if (sleepMinutes != null) " ($sleepMinutes mnt)" else "") to "timer",
                                "Gaya lirik: ${lyricStyle.label}" to "lyricToggle",
                                "Lihat antrean" to "queue"
                            ).forEach { (label, key) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (key == "lyricToggle") {
                                                onChangeLyricStyle(if (lyricStyle == LyricStyle.BARIS) LyricStyle.CHAT else LyricStyle.BARIS)
                                            } else {
                                                showSheet = key
                                            }
                                        }
                                        .padding(vertical = 13.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
