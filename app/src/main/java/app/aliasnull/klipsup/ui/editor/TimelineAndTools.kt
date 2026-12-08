package app.aliasnull.klipsup.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.data.AspectRatioPreset
import app.aliasnull.klipsup.data.ResolutionPreset
import app.aliasnull.klipsup.data.TimelineClip
import app.aliasnull.klipsup.data.TimelineTrack
import app.aliasnull.klipsup.data.TrackType
import app.aliasnull.klipsup.data.VideoSettings
import app.aliasnull.klipsup.ui.theme.KlipsupColors
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun MultiTrackTimeline(
    tracks: List<TimelineTrack>,
    clips: List<TimelineClip>,
    durationSec: Float,
    currentTimeSec: Float,
    selectedClipId: String?,
    onSeek: (Float) -> Unit,
    onSelectClip: (String?) -> Unit,
    onAddLayerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pxPerSecDp = 30f
    val density = LocalDensity.current
    val pxPerSec = with(density) { pxPerSecDp.dp.toPx() }
    val totalWidthDp = (durationSec * pxPerSecDp).coerceAtLeast(380f)
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(KlipsupColors.BgObsidian)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left Track Headers + Add Layer Button
            Column(
                modifier = Modifier
                    .width(82.dp)
                    .fillMaxHeight()
                    .background(KlipsupColors.SurfaceCard)
                    .border(BorderStroke(0.5.dp, KlipsupColors.BorderSubtle))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .clickable(onClick = onAddLayerClick)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Layer", tint = KlipsupColors.AccentCyan, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("Layer", color = KlipsupColors.AccentCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Column(modifier = Modifier.weight(1f).verticalScroll(vScroll)) {
                    tracks.forEach { track ->
                        TrackHeaderRow(track)
                    }
                }
            }

            // Right Interactive Scrubbable Ruler + Dynamic Lanes + Draggable Playhead
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(hScroll)
            ) {
                Column(modifier = Modifier.width(totalWidthDp.dp)) {
                    // Interactive Time Ruler (Tap OR Drag horizontally to scrub playhead!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .background(KlipsupColors.SurfaceCard)
                            .pointerInput(durationSec, pxPerSec) {
                                detectTapGestures { offset ->
                                    val sec = (offset.x / pxPerSec).coerceIn(0f, durationSec)
                                    onSeek(sec)
                                }
                            }
                            .pointerInput(durationSec, pxPerSec) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val sec = (change.position.x / pxPerSec).coerceIn(0f, durationSec)
                                    onSeek(sec)
                                }
                            }
                    ) {
                        var t = 0
                        while (t <= durationSec.toInt()) {
                            Text(
                                text = String.format("00:%02d", t),
                                color = KlipsupColors.TextMuted,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier
                                    .offset(x = (t * pxPerSecDp + 4f).dp)
                                    .align(Alignment.CenterStart)
                            )
                            t += 5
                        }
                    }

                    // Vertically Scrollable Dynamic Track Lanes (Also scrubbable by dragging!)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(vScroll)
                            .pointerInput(durationSec, pxPerSec) {
                                detectHorizontalDragGestures { change, _ ->
                                    change.consume()
                                    val sec = (change.position.x / pxPerSec).coerceIn(0f, durationSec)
                                    onSeek(sec)
                                }
                            }
                    ) {
                        tracks.forEach { track ->
                            TrackLane(
                                track = track,
                                clips = clips.filter { it.trackId == track.id },
                                pxPerSecDp = pxPerSecDp,
                                selectedClipId = selectedClipId,
                                onSelectClip = onSelectClip
                            )
                        }
                    }
                }

                // Draggable Cyan Playhead Needle + Handle
                Box(
                    modifier = Modifier
                        .offset(x = (currentTimeSec * pxPerSecDp - 6f).dp)
                        .width(14.dp)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(KlipsupColors.AccentCyan)
                    )
                    Box(
                        modifier = Modifier
                            .padding(top = 14.dp)
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(KlipsupColors.AccentCyan)
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackHeaderRow(track: TimelineTrack) {
    val (icon, tint) = when (track.type) {
        TrackType.CODE_3D -> Icons.Default.ViewInAr to KlipsupColors.AccentCyan
        TrackType.MEDIA -> Icons.Default.Movie to KlipsupColors.AccentAmber
        TrackType.OVERLAY -> Icons.Default.Layers to Color(0xFF38BDF8)
        TrackType.TEXT -> Icons.Default.TextFields to KlipsupColors.TextSecondary
        TrackType.AUDIO -> Icons.Default.GraphicEq to KlipsupColors.AccentEmerald
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .border(BorderStroke(0.5.dp, KlipsupColors.BorderSubtle.copy(alpha = 0.5f)))
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = track.name,
            color = KlipsupColors.TextPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrackLane(
    track: TimelineTrack,
    clips: List<TimelineClip>,
    pxPerSecDp: Float,
    selectedClipId: String?,
    onSelectClip: (String?) -> Unit
) {
    val bgColor = when (track.type) {
        TrackType.CODE_3D -> KlipsupColors.AccentCyanDim.copy(alpha = 0.55f)
        TrackType.MEDIA -> KlipsupColors.AccentAmberDim.copy(alpha = 0.65f)
        TrackType.OVERLAY -> Color(0xFF0C4A6E).copy(alpha = 0.65f)
        TrackType.TEXT -> KlipsupColors.SurfaceElevated
        TrackType.AUDIO -> KlipsupColors.AccentEmeraldDim.copy(alpha = 0.65f)
    }
    val borderColor = when (track.type) {
        TrackType.CODE_3D -> KlipsupColors.AccentCyan
        TrackType.MEDIA -> KlipsupColors.AccentAmber
        TrackType.OVERLAY -> Color(0xFF38BDF8)
        TrackType.TEXT -> KlipsupColors.AccentSlate
        TrackType.AUDIO -> KlipsupColors.AccentEmerald
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .border(BorderStroke(0.5.dp, KlipsupColors.BorderSubtle.copy(alpha = 0.35f)))
    ) {
        clips.forEach { clip ->
            val isSelected = clip.id == selectedClipId
            Box(
                modifier = Modifier
                    .offset(x = (clip.startSec * pxPerSecDp).dp, y = 4.dp)
                    .width((clip.durationSec * pxPerSecDp).coerceAtLeast(38f).dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(bgColor)
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) Color.White else borderColor,
                        shape = RoundedCornerShape(7.dp)
                    )
                    .clickable { onSelectClip(if (isSelected) null else clip.id) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (track.type == TrackType.AUDIO) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val bars = (size.width / 6f).toInt().coerceAtLeast(8)
                        for (i in 0 until bars) {
                            val x = i * 6f
                            val amp = (abs(sin(i * 0.7f)) * 0.75f + 0.15f) * (size.height * 0.8f)
                            drawLine(
                                color = KlipsupColors.AccentEmerald,
                                start = Offset(x, (size.height - amp) / 2f),
                                end = Offset(x, (size.height + amp) / 2f),
                                strokeWidth = 2.5f
                            )
                        }
                    }
                    Text(
                        text = clip.name,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = clip.name,
                        color = KlipsupColors.TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun ManualToolsBar(
    hasSelection: Boolean,
    onToolAction: (String) -> Unit
) {
    val tools = listOf(
        Pair("+ Layer", Icons.Default.Add),
        Pair("Overlay", Icons.Default.Layers),
        Pair("Audio", Icons.Default.GraphicEq),
        Pair("Text", Icons.Default.TextFields),
        Pair("Split", Icons.Default.ContentCut),
        Pair("Speed", Icons.Default.Speed),
        Pair("Keyframe", Icons.Default.Diamond),
        Pair("Effects", Icons.Default.AutoFixHigh),
        Pair("Filter", Icons.Default.FilterVintage),
        Pair("Delete", Icons.Default.Delete)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(KlipsupColors.SurfaceCard)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tools.forEach { (label, icon) ->
            val tint = when {
                label == "Delete" && hasSelection -> KlipsupColors.DangerRed
                label == "+ Layer" || label == "Overlay" || (label == "Split" && hasSelection) -> KlipsupColors.AccentCyan
                label == "Audio" -> KlipsupColors.AccentEmerald
                else -> KlipsupColors.TextPrimary
            }
            Surface(
                color = KlipsupColors.BgObsidian,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, KlipsupColors.BorderSubtle),
                modifier = Modifier.clickable { onToolAction(label) }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(label, color = KlipsupColors.TextSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun AddLayerDialog(
    onAddLayer: (TrackType) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KlipsupColors.SurfaceCard,
        title = { Text("Add New Layer", color = KlipsupColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TrackType.entries.forEach { type ->
                    Surface(
                        color = KlipsupColors.BgObsidian,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KlipsupColors.BorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onAddLayer(type)
                                onDismiss()
                            }
                    ) {
                        Text(
                            text = "+ ${type.label} Layer",
                            color = KlipsupColors.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = KlipsupColors.TextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QualitySettingsSheet(
    settings: VideoSettings,
    onUpdate: (VideoSettings) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KlipsupColors.SurfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Project & Export Quality", color = KlipsupColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)

            Text("Aspect Ratio", color = KlipsupColors.TextSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioPreset.entries.forEach { preset ->
                    OptionChip(
                        label = preset.label,
                        selected = settings.aspectRatio == preset,
                        onClick = { onUpdate(settings.copy(aspectRatio = preset)) }
                    )
                }
            }

            Text("Resolution", color = KlipsupColors.TextSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResolutionPreset.entries.forEach { res ->
                    OptionChip(
                        label = res.label,
                        selected = settings.resolution == res,
                        onClick = { onUpdate(settings.copy(resolution = res)) }
                    )
                }
            }

            Text("Frame Rate (FPS)", color = KlipsupColors.TextSecondary, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(24, 30, 60).forEach { fps ->
                    OptionChip(
                        label = "${fps}fps",
                        selected = settings.fps == fps,
                        onClick = { onUpdate(settings.copy(fps = fps)) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Bitrate", color = KlipsupColors.TextSecondary, fontSize = 12.sp)
                Text("${settings.bitrateMbps} Mbps · ${settings.codec}", color = KlipsupColors.AccentCyan, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            Slider(
                value = settings.bitrateMbps.toFloat(),
                onValueChange = { onUpdate(settings.copy(bitrateMbps = it.toInt())) },
                valueRange = 4f..50f,
                colors = SliderDefaults.colors(
                    thumbColor = KlipsupColors.AccentCyan,
                    activeTrackColor = KlipsupColors.AccentCyan
                )
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun OptionChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) KlipsupColors.AccentCyanDim.copy(alpha = 0.5f) else KlipsupColors.BgObsidian,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) KlipsupColors.AccentCyan else KlipsupColors.BorderSubtle),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) KlipsupColors.AccentCyan else KlipsupColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}
