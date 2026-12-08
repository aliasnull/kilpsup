package app.aliasnull.klipsup.ui.editor

import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.CropDin
import androidx.compose.material.icons.filled.CropLandscape
import androidx.compose.material.icons.filled.CropPortrait
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.data.AspectRatioPreset
import app.aliasnull.klipsup.data.ResolutionPreset
import app.aliasnull.klipsup.data.TimelineClip
import app.aliasnull.klipsup.data.TrackType
import app.aliasnull.klipsup.data.VideoSettings
import app.aliasnull.klipsup.ui.theme.KlipsupColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CapcutTimeline(
    clips: List<TimelineClip>,
    durationSec: Float,
    currentTimeSec: Float,
    isPlaying: Boolean,
    isMuted: Boolean,
    selectedClipId: String?,
    onToggleMute: () -> Unit,
    onUserScrollSeek: (Float) -> Unit,
    onSelectClip: (String?) -> Unit,
    onAddMainMedia: () -> Unit,
    onAddAudio: () -> Unit,
    onAddSubtitle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pxPerSecDp = 52f
    val density = LocalDensity.current
    val pxPerSec = with(density) { pxPerSecDp.dp.toPx() }
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    val mainClips = clips.filter { it.trackType == TrackType.MEDIA || it.trackType == TrackType.CODE_3D }
    val overlayClips = clips.filter { it.trackType == TrackType.OVERLAY }
    val audioClips = clips.filter { it.trackType == TrackType.AUDIO }
    val textClips = clips.filter { it.trackType == TrackType.TEXT }

    // User slides timeline horizontally -> updates currentTimeSec smoothly
    LaunchedEffect(hScroll, durationSec, pxPerSec) {
        snapshotFlow { hScroll.value }
            .distinctUntilChanged()
            .collect { scrollPx ->
                if (hScroll.isScrollInProgress) {
                    val sec = (scrollPx / pxPerSec).coerceIn(0f, durationSec)
                    onUserScrollSeek(sec)
                }
            }
    }

    // Playback or button seek -> slides timeline smoothly under fixed center playhead
    LaunchedEffect(currentTimeSec, isPlaying, pxPerSec) {
        if (!hScroll.isScrollInProgress) {
            val targetPx = (currentTimeSec * pxPerSec).roundToInt().coerceIn(0, hScroll.maxValue)
            if (abs(hScroll.value - targetPx) > 2) {
                hScroll.scrollTo(targetPx)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF0E0F12))
    ) {
        val halfWidth = maxWidth / 2
        val timelineContentWidth = (durationSec * pxPerSecDp).coerceAtLeast(180f).dp

        // Horizontally Sliding Timeline Surface
        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(hScroll)
        ) {
            // Left Half-Screen Gutter (Mute button right beside 00:00 like KwaiCut/CapCut)
            Box(
                modifier = Modifier
                    .width(halfWidth)
                    .fillMaxHeight()
                    .padding(top = 34.dp, end = 18.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clickable(onClick = onToggleMute)
                        .padding(6.dp)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Mute",
                        tint = if (isMuted) KlipsupColors.DangerRed else KlipsupColors.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isMuted) "Muted" else "Mute",
                        color = KlipsupColors.TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            // Sliding Ruler + Auto-Spawned Tracks
            Column(
                modifier = Modifier
                    .width(timelineContentWidth + 56.dp)
                    .fillMaxHeight()
            ) {
                // Time Ruler (00:00 · 00:02 · 00:04 ...)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                ) {
                    var t = 0
                    while (t <= durationSec.toInt()) {
                        Text(
                            text = String.format("%02d:%02d", t / 60, t % 60),
                            color = KlipsupColors.TextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .offset(x = (t * pxPerSecDp).dp)
                                .align(Alignment.CenterStart)
                        )
                        t += 2
                    }
                }

                // Vertically scrollable auto-layers
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(vScroll),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 1. Main Track + Inline "+" Add Media Button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        mainClips.forEach { clip ->
                            MediaClipBlock(
                                clip = clip,
                                pxPerSecDp = pxPerSecDp,
                                selected = clip.id == selectedClipId,
                                onSelect = { onSelectClip(if (clip.id == selectedClipId) null else clip.id) }
                            )
                        }
                        val endOfMain = (mainClips.maxOfOrNull { it.endSec } ?: 0f)
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .offset(x = (endOfMain * pxPerSecDp + 8f).dp, y = 13.dp)
                                .size(28.dp)
                                .clickable(onClick = onAddMainMedia)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Add, contentDescription = "Add Media", tint = Color.Black, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // 2. Auto-spawned Overlay Track (ONLY appears when an Overlay exists!)
                    if (overlayClips.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                        ) {
                            overlayClips.forEach { clip ->
                                SimpleClipPill(
                                    clip = clip,
                                    pxPerSecDp = pxPerSecDp,
                                    bg = Color(0xFF0C4A6E),
                                    border = KlipsupColors.AccentCyan,
                                    selected = clip.id == selectedClipId,
                                    onSelect = { onSelectClip(if (clip.id == selectedClipId) null else clip.id) }
                                )
                            }
                        }
                    }

                    // 3. Audio Track (or clean "+ Add audio" bar like KwaiCut!)
                    if (audioClips.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                        ) {
                            audioClips.forEach { clip ->
                                AudioClipBlock(
                                    clip = clip,
                                    pxPerSecDp = pxPerSecDp,
                                    selected = clip.id == selectedClipId,
                                    onSelect = { onSelectClip(if (clip.id == selectedClipId) null else clip.id) }
                                )
                            }
                        }
                    } else {
                        InlineAddTrackBar("+ Add audio", onAddAudio)
                    }

                    // 4. Subtitle / Text Track (or clean "+ Add subtitle" bar like KwaiCut!)
                    if (textClips.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                        ) {
                            textClips.forEach { clip ->
                                SimpleClipPill(
                                    clip = clip,
                                    pxPerSecDp = pxPerSecDp,
                                    bg = Color(0xFF272A34),
                                    border = Color(0xFF64748B),
                                    selected = clip.id == selectedClipId,
                                    onSelect = { onSelectClip(if (clip.id == selectedClipId) null else clip.id) }
                                )
                            }
                        }
                    } else {
                        InlineAddTrackBar("+ Add subtitle", onAddSubtitle)
                    }
                }
            }

            // Right Half-Screen Gutter so end of timeline can slide to center playhead
            Spacer(modifier = Modifier.width(halfWidth))
        }

        // FIXED CENTER WHITE PLAYHEAD (CapCut / KwaiCut Signature!)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(2.dp)
                .fillMaxHeight()
                .background(Color.White)
        )
    }
}

@Composable
private fun InlineAddTrackBar(label: String, onClick: () -> Unit) {
    Surface(
        color = Color(0xFF1A1C22),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier
            .width(200.dp)
            .height(28.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(label, color = KlipsupColors.TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun MediaClipBlock(
    clip: TimelineClip,
    pxPerSecDp: Float,
    selected: Boolean,
    onSelect: () -> Unit
) {
    val context = LocalContext.current
    val thumb by produceState<Bitmap?>(initialValue = null, clip.mediaUri) {
        value = if (clip.mediaUri.isBlank()) null else withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.loadThumbnail(Uri.parse(clip.mediaUri), Size(180, 120), null)
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .offset(x = (clip.startSec * pxPerSecDp).dp)
            .width((clip.durationSec * pxPerSecDp).coerceAtLeast(44f).dp)
            .height(52.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (clip.trackType == TrackType.CODE_3D) KlipsupColors.AccentCyanDim else Color(0xFF1E222B))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Color.White else KlipsupColors.BorderSubtle,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onSelect)
    ) {
        if (thumb != null) {
            Image(
                bitmap = thumb!!.asImageBitmap(),
                contentDescription = clip.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Text(
            text = clip.name,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun SimpleClipPill(
    clip: TimelineClip,
    pxPerSecDp: Float,
    bg: Color,
    border: Color,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .offset(x = (clip.startSec * pxPerSecDp).dp)
            .width((clip.durationSec * pxPerSecDp).coerceAtLeast(44f).dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else border, RoundedCornerShape(6.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(clip.name, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AudioClipBlock(
    clip: TimelineClip,
    pxPerSecDp: Float,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .offset(x = (clip.startSec * pxPerSecDp).dp)
            .width((clip.durationSec * pxPerSecDp).coerceAtLeast(50f).dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(6.dp))
            .background(KlipsupColors.AccentEmeraldDim)
            .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else KlipsupColors.AccentEmerald, RoundedCornerShape(6.dp))
            .clickable(onClick = onSelect)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bars = (size.width / 6f).toInt().coerceAtLeast(8)
            for (i in 0 until bars) {
                val x = i * 6f
                val amp = (abs(sin(i * 0.7f)) * 0.75f + 0.15f) * (size.height * 0.75f)
                drawLine(
                    color = KlipsupColors.AccentEmerald,
                    start = Offset(x, (size.height - amp) / 2f),
                    end = Offset(x, (size.height + amp) / 2f),
                    strokeWidth = 2.5f
                )
            }
        }
        Text(clip.name, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun BottomNleToolbar(
    hasSelection: Boolean,
    onToolAction: (String) -> Unit
) {
    val items = listOf(
        Triple("Split", Icons.Default.ContentCut, hasSelection),
        Triple("Audio", Icons.Default.MusicNote, false),
        Triple("Subtitles", Icons.Default.Subtitles, false),
        Triple("Overlay", Icons.Default.Layers, false),
        Triple("Effects", Icons.Default.AutoFixHigh, false),
        Triple("Filter", Icons.Default.FilterVintage, false),
        Triple("Delete", Icons.Default.Delete, hasSelection)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0B0E))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        items.forEach { (label, icon, highlight) ->
            val tint = when {
                label == "Delete" && hasSelection -> KlipsupColors.DangerRed
                highlight -> KlipsupColors.AccentCyan
                else -> KlipsupColors.TextPrimary
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onToolAction(label) }
            ) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
                Spacer(modifier = Modifier.height(4.dp))
                Text(label, color = KlipsupColors.TextSecondary, fontSize = 10.sp)
            }
        }
    }
}

@Composable
fun ExportQualityPanel(
    settings: VideoSettings,
    durationSec: Float,
    onUpdate: (VideoSettings) -> Unit
) {
    val resolutions = ResolutionPreset.entries
    val resIndex = resolutions.indexOf(settings.resolution).coerceAtLeast(0)

    val fpsSteps = listOf(24, 25, 30, 50, 60)
    val fpsIndex = fpsSteps.indexOf(settings.fps).let { if (it >= 0) it else 2 }
    val fpsDesc = when (fpsSteps[fpsIndex]) {
        24 -> "Cinema standard"
        25 -> "PAL standard"
        30 -> "NTSC standard"
        50 -> "Smooth 50fps"
        else -> "Ultra smooth 60fps"
    }

    val bitrateSteps = listOf(5, 10, 20, 50, 100)
    val bitrateIndex = bitrateSteps.indices.minByOrNull { abs(bitrateSteps[it] - settings.bitrateMbps) } ?: 2

    Surface(
        color = Color(0xFF14161B),
        shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
        border = BorderStroke(0.5.dp, KlipsupColors.BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Video | GIF Segmented Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("Video", "GIF").forEach { fmt ->
                    val active = settings.exportFormat == fmt
                    Surface(
                        color = if (active) Color(0xFF323642) else Color(0xFF1C1F26),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onUpdate(settings.copy(exportFormat = fmt)) }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = fmt,
                                color = if (active) Color.White else KlipsupColors.TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // 2. Aspect Ratio Icon Row (Original | 9:16 | 16:9 | 4:5 | 1:1)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                val ratioIcons = listOf(
                    AspectRatioPreset.ORIGINAL to Icons.Default.Fullscreen,
                    AspectRatioPreset.PORTRAIT_9_16 to Icons.Default.CropPortrait,
                    AspectRatioPreset.LANDSCAPE_16_9 to Icons.Default.CropLandscape,
                    AspectRatioPreset.PORTRAIT_4_5 to Icons.Default.CropDin,
                    AspectRatioPreset.SQUARE_1_1 to Icons.Default.CropSquare
                )
                ratioIcons.forEach { (preset, icon) ->
                    val active = settings.aspectRatio == preset
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable { onUpdate(settings.copy(aspectRatio = preset)) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            icon,
                            contentDescription = preset.label,
                            tint = if (active) Color.White else KlipsupColors.TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preset.label,
                            color = if (active) Color.White else KlipsupColors.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                }
            }

            // 3. Resolution Stepped Slider
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Resolution", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(settings.resolution.label, color = KlipsupColors.TextSecondary, fontSize = 12.sp)
                }
                Slider(
                    value = resIndex.toFloat(),
                    onValueChange = { idx ->
                        onUpdate(settings.copy(resolution = resolutions[idx.roundToInt().coerceIn(0, resolutions.lastIndex)]))
                    },
                    valueRange = 0f..resolutions.lastIndex.toFloat(),
                    steps = resolutions.size - 2,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4B5563), inactiveTrackColor = Color(0xFF2B2F3A))
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    resolutions.forEach { r ->
                        Text(
                            text = r.label,
                            color = if (r == settings.resolution) Color.White else KlipsupColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // 4. Frame Rate Stepped Slider
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Frame rate", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(fpsDesc, color = KlipsupColors.TextSecondary, fontSize = 12.sp)
                }
                Slider(
                    value = fpsIndex.toFloat(),
                    onValueChange = { idx ->
                        onUpdate(settings.copy(fps = fpsSteps[idx.roundToInt().coerceIn(0, fpsSteps.lastIndex)]))
                    },
                    valueRange = 0f..fpsSteps.lastIndex.toFloat(),
                    steps = fpsSteps.size - 2,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4B5563), inactiveTrackColor = Color(0xFF2B2F3A))
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    fpsSteps.forEach { f ->
                        Text(
                            text = f.toString(),
                            color = if (f == settings.fps) Color.White else KlipsupColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // 5. Bitrate Stepped Slider
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Bitrate (Mbps)  ${settings.bitrateMbps}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(if (settings.bitrateMbps in 10..25) "Recommended selection" else "Custom bitrate", color = KlipsupColors.TextSecondary, fontSize = 12.sp)
                }
                Slider(
                    value = bitrateIndex.toFloat(),
                    onValueChange = { idx ->
                        onUpdate(settings.copy(bitrateMbps = bitrateSteps[idx.roundToInt().coerceIn(0, bitrateSteps.lastIndex)]))
                    },
                    valueRange = 0f..bitrateSteps.lastIndex.toFloat(),
                    steps = bitrateSteps.size - 2,
                    colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFF4B5563), inactiveTrackColor = Color(0xFF2B2F3A))
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    bitrateSteps.forEach { b ->
                        Text(
                            text = b.toString(),
                            color = if (b == settings.bitrateMbps) Color.White else KlipsupColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // 6. Live Estimated Export File Size
            Text(
                text = settings.estimatedSizeLabel(durationSec),
                color = KlipsupColors.TextSecondary,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
