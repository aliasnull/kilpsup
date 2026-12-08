package app.aliasnull.klipsup.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.FilterVintage
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun MultiTrackTimeline(
    clips: List<TimelineClip>,
    durationSec: Float,
    currentTimeSec: Float,
    selectedClipId: String?,
    onSeek: (Float) -> Unit,
    onSelectClip: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val pxPerSecDp = 28f
    val totalWidthDp = (durationSec * pxPerSecDp).coerceAtLeast(360f)
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(KlipsupColors.BgObsidian)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Track Headers
            Column(
                modifier = Modifier
                    .width(74.dp)
                    .fillMaxHeight()
                    .background(KlipsupColors.SurfaceCard)
                    .border(BorderStroke(0.5.dp, KlipsupColors.BorderSubtle))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("TRACKS", color = KlipsupColors.TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                TrackHeaderRow("3D", Icons.Default.ViewInAr, KlipsupColors.AccentCyan)
                TrackHeaderRow("Media", Icons.Default.Movie, KlipsupColors.AccentAmber)
                TrackHeaderRow("Text", Icons.Default.TextFields, KlipsupColors.TextSecondary)
                TrackHeaderRow("Audio", Icons.Default.GraphicEq, KlipsupColors.AccentEmerald)
            }

            // Scrollable Timeline Lanes + Playhead
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .horizontalScroll(scrollState)
            ) {
                Column(modifier = Modifier.width(totalWidthDp.dp)) {
                    // Time Ruler (tap to scrub)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .background(KlipsupColors.SurfaceCard)
                            .pointerInput(durationSec) {
                                detectTapGestures { offset ->
                                    val sec = (offset.x / size.width) * durationSec
                                    onSeek(sec.coerceIn(0f, durationSec))
                                }
                            }
                    ) {
                        val step = 5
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
                            t += step
                        }
                    }

                    TrackLane(
                        trackType = TrackType.CODE_3D,
                        clips = clips.filter { it.trackType == TrackType.CODE_3D },
                        pxPerSecDp = pxPerSecDp,
                        selectedClipId = selectedClipId,
                        onSelectClip = onSelectClip
                    )
                    TrackLane(
                        trackType = TrackType.MEDIA,
                        clips = clips.filter { it.trackType == TrackType.MEDIA },
                        pxPerSecDp = pxPerSecDp,
                        selectedClipId = selectedClipId,
                        onSelectClip = onSelectClip
                    )
                    TrackLane(
                        trackType = TrackType.TEXT,
                        clips = clips.filter { it.trackType == TrackType.TEXT },
                        pxPerSecDp = pxPerSecDp,
                        selectedClipId = selectedClipId,
                        onSelectClip = onSelectClip
                    )
                    TrackLane(
                        trackType = TrackType.AUDIO,
                        clips = clips.filter { it.trackType == TrackType.AUDIO },
                        pxPerSecDp = pxPerSecDp,
                        selectedClipId = selectedClipId,
                        onSelectClip = onSelectClip
                    )
                }

                // Vertical Cyan Playhead Line
                Box(
                    modifier = Modifier
                        .offset(x = (currentTimeSec * pxPerSecDp).dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(KlipsupColors.AccentCyan)
                )
            }
        }
    }
}

@Composable
private fun TrackHeaderRow(label: String, icon: ImageVector, tint: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .border(BorderStroke(0.5.dp, KlipsupColors.BorderSubtle.copy(alpha = 0.5f)))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, color = KlipsupColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TrackLane(
    trackType: TrackType,
    clips: List<TimelineClip>,
    pxPerSecDp: Float,
    selectedClipId: String?,
    onSelectClip: (String?) -> Unit
) {
    val bgColor = when (trackType) {
        TrackType.CODE_3D -> KlipsupColors.AccentCyanDim.copy(alpha = 0.55f)
        TrackType.MEDIA -> KlipsupColors.AccentAmberDim.copy(alpha = 0.65f)
        TrackType.TEXT -> KlipsupColors.SurfaceElevated
        TrackType.AUDIO -> KlipsupColors.AccentEmeraldDim.copy(alpha = 0.65f)
    }
    val borderColor = when (trackType) {
        TrackType.CODE_3D -> KlipsupColors.AccentCyan
        TrackType.MEDIA -> KlipsupColors.AccentAmber
        TrackType.TEXT -> KlipsupColors.AccentSlate
        TrackType.AUDIO -> KlipsupColors.AccentEmerald
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .border(BorderStroke(0.5.dp, KlipsupColors.BorderSubtle.copy(alpha = 0.35f)))
    ) {
        clips.forEach { clip ->
            val isSelected = clip.id == selectedClipId
            Box(
                modifier = Modifier
                    .offset(x = (clip.startSec * pxPerSecDp).dp, y = 4.dp)
                    .width((clip.durationSec * pxPerSecDp).coerceAtLeast(36f).dp)
                    .height(34.dp)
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
                if (trackType == TrackType.AUDIO) {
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
        Pair("Split", Icons.Default.ContentCut),
        Pair("Trim", Icons.Default.Tune),
        Pair("Speed", Icons.Default.Speed),
        Pair("Keyframe", Icons.Default.Diamond),
        Pair("Effects", Icons.Default.AutoFixHigh),
        Pair("Text", Icons.Default.TextFields),
        Pair("Audio", Icons.Default.GraphicEq),
        Pair("Filter", Icons.Default.FilterVintage),
        Pair("Delete", Icons.Default.Delete)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(KlipsupColors.SurfaceCard)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tools.forEach { (label, icon) ->
            val isDanger = label == "Delete"
            val tint = when {
                isDanger && hasSelection -> KlipsupColors.DangerRed
                label == "Split" && hasSelection -> KlipsupColors.AccentCyan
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

            // Aspect Ratio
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

            // Resolution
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

            // FPS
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

            // Bitrate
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
