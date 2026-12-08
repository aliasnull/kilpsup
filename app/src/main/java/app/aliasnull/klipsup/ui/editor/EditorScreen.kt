package app.aliasnull.klipsup.ui.editor

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.data.TimelineClip
import app.aliasnull.klipsup.data.TrackType
import app.aliasnull.klipsup.ui.theme.KlipsupColors
import kotlinx.coroutines.delay

@Composable
fun EditorScreen(
    project: KlipsupProject,
    onProjectChanged: (KlipsupProject) -> Unit,
    onOpenAgent: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenCode: () -> Unit,
    onOpenTerminal: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var currentTimeSec by remember { mutableFloatStateOf(0f) }
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var showQualityPanel by remember { mutableStateOf(false) }

    val undoStack = remember(project.id) { mutableStateListOf<KlipsupProject>() }
    val redoStack = remember(project.id) { mutableStateListOf<KlipsupProject>() }

    fun commitEdit(next: KlipsupProject) {
        undoStack.add(project)
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
        val maxEnd = next.clips.maxOfOrNull { it.endSec } ?: 15f
        onProjectChanged(
            next.copy(
                durationSec = maxEnd.coerceAtLeast(15f),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    val stageController = remember { StageController() }
    val mediaPlayer = remember { MediaPlayer() }
    var loadedAudioUri by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            }
        }
    }

    // Real Main Media Picker (Photo or Video -> auto-added to Main track)
    val mainMediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val mime = context.contentResolver.getType(uri).orEmpty()
            val isVid = mime.startsWith("video/")
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: if (isVid) "clip.mp4" else "photo.jpg"
            val startAt = project.clips.filter { it.trackType == TrackType.MEDIA }.maxOfOrNull { it.endSec } ?: 0f
            val newClip = TimelineClip(
                trackId = "main_track",
                trackType = TrackType.MEDIA,
                name = fileName,
                startSec = startAt,
                durationSec = if (isVid) 8f else 4f,
                mediaUri = uri.toString(),
                isVideo = isVid
            )
            commitEdit(project.copy(clips = project.clips + newClip))
        }
    }

    // Real Overlay Picker (auto-spawns Overlay layer!)
    val overlayPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val mime = context.contentResolver.getType(uri).orEmpty()
            val isVid = mime.startsWith("video/")
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "overlay"
            val newClip = TimelineClip(
                trackId = "overlay_track",
                trackType = TrackType.OVERLAY,
                name = fileName,
                startSec = currentTimeSec,
                durationSec = 5f,
                mediaUri = uri.toString(),
                isVideo = isVid
            )
            commitEdit(project.copy(clips = project.clips + newClip))
        }
    }

    // Real Audio Picker (auto-spawns Audio layer + plays with MediaPlayer!)
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "audio.mp3"
            val newClip = TimelineClip(
                trackId = "audio_track",
                trackType = TrackType.AUDIO,
                name = fileName,
                startSec = currentTimeSec,
                durationSec = 15f,
                mediaUri = uri.toString()
            )
            commitEdit(project.copy(clips = project.clips + newClip))
        }
    }

    val activeMediaClip = remember(project.clips, currentTimeSec) {
        project.clips.firstOrNull {
            it.trackType == TrackType.MEDIA && currentTimeSec >= it.startSec && currentTimeSec <= it.endSec
        }
    }
    val activeOverlayClip = remember(project.clips, currentTimeSec) {
        project.clips.firstOrNull {
            it.trackType == TrackType.OVERLAY && currentTimeSec >= it.startSec && currentTimeSec <= it.endSec
        }
    }
    val activeCaption = remember(project.clips, currentTimeSec) {
        project.clips
            .filter { it.trackType == TrackType.TEXT && currentTimeSec >= it.startSec && currentTimeSec <= it.endSec }
            .joinToString("\n") { it.content.ifBlank { it.name } }
    }
    val activeAudioClip = remember(project.clips, currentTimeSec) {
        project.clips.firstOrNull {
            (it.trackType == TrackType.AUDIO || (it.trackType == TrackType.MEDIA && it.isVideo)) &&
                it.mediaUri.isNotBlank() &&
                currentTimeSec >= it.startSec && currentTimeSec <= it.endSec
        }
    }

    // Real Audio Playback Sync
    LaunchedEffect(isPlaying, isMuted, activeAudioClip?.mediaUri) {
        val clip = activeAudioClip
        if (isPlaying && !isMuted && clip != null) {
            runCatching {
                if (loadedAudioUri != clip.mediaUri) {
                    mediaPlayer.reset()
                    mediaPlayer.setDataSource(context, Uri.parse(clip.mediaUri))
                    mediaPlayer.prepare()
                    loadedAudioUri = clip.mediaUri
                }
                val offsetMs = ((currentTimeSec - clip.startSec) * 1000f).toInt().coerceAtLeast(0)
                mediaPlayer.seekTo(offsetMs)
                mediaPlayer.start()
            }
        } else {
            runCatching { if (mediaPlayer.isPlaying) mediaPlayer.pause() }
        }
    }

    LaunchedEffect(isPlaying, project.settings.fps) {
        val frameMs = (1000L / project.settings.fps.coerceIn(24, 60))
        while (isPlaying) {
            delay(frameMs)
            val next = currentTimeSec + (frameMs / 1000f)
            if (next >= project.durationSec) {
                currentTimeSec = 0f
                isPlaying = false
            } else {
                currentTimeSec = next
            }
        }
    }

    fun addSubtitleAtPlayhead() {
        val newClip = TimelineClip(
            trackId = "text_track",
            trackType = TrackType.TEXT,
            name = "Subtitle @ ${currentTimeSec.toInt()}s",
            startSec = currentTimeSec,
            durationSec = 4f,
            content = "Subtitle Text"
        )
        commitEdit(project.copy(clips = project.clips + newClip))
        selectedClipId = newClip.id
    }

    fun handleTool(tool: String) {
        when (tool) {
            "Audio" -> audioPicker.launch(arrayOf("audio/*"))
            "Overlay" -> overlayPicker.launch(arrayOf("image/*", "video/*"))
            "Subtitles" -> addSubtitleAtPlayhead()
            "Split" -> {
                val clip = project.clips.find { it.id == selectedClipId }
                    ?: project.clips.firstOrNull { currentTimeSec > it.startSec + 0.25f && currentTimeSec < it.endSec - 0.25f }
                if (clip != null && currentTimeSec > clip.startSec + 0.2f && currentTimeSec < clip.endSec - 0.2f) {
                    val firstDur = currentTimeSec - clip.startSec
                    val secondDur = clip.durationSec - firstDur
                    val updated = project.clips.flatMap { c ->
                        if (c.id == clip.id) {
                            listOf(
                                c.copy(durationSec = firstDur),
                                c.copy(
                                    id = java.util.UUID.randomUUID().toString(),
                                    name = "${c.name}_2",
                                    startSec = currentTimeSec,
                                    durationSec = secondDur
                                )
                            )
                        } else listOf(c)
                    }
                    commitEdit(project.copy(clips = updated))
                } else {
                    Toast.makeText(context, "Slide timeline inside a clip to Split", Toast.LENGTH_SHORT).show()
                }
            }
            "Delete" -> {
                if (selectedClipId != null) {
                    commitEdit(project.copy(clips = project.clips.filterNot { it.id == selectedClipId }))
                    selectedClipId = null
                } else {
                    Toast.makeText(context, "Tap a clip to delete", Toast.LENGTH_SHORT).show()
                }
            }
            else -> Toast.makeText(context, "$tool ready", Toast.LENGTH_SHORT).show()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0A0B0E))) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. KwaiCut-Clean Top Bar: Close (×) | 1080P ▾ | Export
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E0F12))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color(0xFF1D2028),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable { showQualityPanel = !showQualityPanel }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(project.settings.summaryLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = if (showQualityPanel) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Quality",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        color = KlipsupColors.AccentCyan,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.clickable {
                            showQualityPanel = false
                            Toast.makeText(
                                context,
                                "Export ${project.settings.resolution.label} ${project.settings.fps}fps (${project.settings.bitrateMbps}Mbps) ready in Milestone 5",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    ) {
                        Text(
                            text = "Export",
                            color = KlipsupColors.BgObsidian,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // 2. Compact Interconnected Full-Screen Launchers (Agent | Code | Browser | Terminal)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E0F12))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToolChipButton("Agent", Icons.Default.AutoAwesome, onOpenAgent, Modifier.weight(1f))
                ToolChipButton("Code", Icons.Default.Code, onOpenCode, Modifier.weight(1f))
                ToolChipButton("Browser", Icons.Default.Language, onOpenBrowser, Modifier.weight(1f))
                ToolChipButton("Terminal", Icons.Default.Terminal, onOpenTerminal, Modifier.weight(1f))
            }

            // 3. Real Multi-Layer Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.50f)
            ) {
                StageView(
                    controller = stageController,
                    aspectRatio = project.settings.aspectRatio,
                    sceneCode = project.sceneCode,
                    activeMediaClip = activeMediaClip,
                    activeOverlayClip = activeOverlayClip,
                    activeCaption = activeCaption,
                    currentTimeSec = currentTimeSec
                )
            }

            // 4. KwaiCut Transport Row (Timecode | < ▶ > | Undo Redo)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E0F12))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatMmSs(currentTimeSec)} / ${formatMmSs(project.durationSec)}",
                    color = KlipsupColors.TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IconButton(
                        onClick = {
                            isPlaying = false
                            currentTimeSec = (currentTimeSec - 0.5f).coerceAtLeast(0f)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Back", tint = Color.White)
                    }
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            isPlaying = false
                            currentTimeSec = (currentTimeSec + 0.5f).coerceAtMost(project.durationSec)
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Forward", tint = Color.White)
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                redoStack.add(project)
                                onProjectChanged(prev)
                            }
                        },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo",
                            tint = if (undoStack.isNotEmpty()) Color.White else KlipsupColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                val next = redoStack.removeAt(redoStack.lastIndex)
                                undoStack.add(project)
                                onProjectChanged(next)
                            }
                        },
                        enabled = redoStack.isNotEmpty(),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Redo",
                            tint = if (redoStack.isNotEmpty()) Color.White else KlipsupColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 5. True CapCut / KwaiCut Fixed-Center-Playhead Sliding Timeline
            CapcutTimeline(
                clips = project.clips,
                durationSec = project.durationSec,
                currentTimeSec = currentTimeSec,
                isPlaying = isPlaying,
                isMuted = isMuted,
                selectedClipId = selectedClipId,
                onToggleMute = { isMuted = !isMuted },
                onUserScrollSeek = { sec ->
                    isPlaying = false
                    currentTimeSec = sec
                },
                onSelectClip = { selectedClipId = it },
                onAddMainMedia = { mainMediaPicker.launch(arrayOf("image/*", "video/*")) },
                onAddAudio = { audioPicker.launch(arrayOf("audio/*")) },
                onAddSubtitle = { addSubtitleAtPlayhead() },
                modifier = Modifier.weight(0.38f)
            )

            // 6. Clean Borderless Bottom NLE Toolbar
            BottomNleToolbar(
                hasSelection = selectedClipId != null,
                onToolAction = { handleTool(it) }
            )
        }

        // Top-Down KwaiCut Quality & Export Dropdown Overlay
        AnimatedVisibility(
            visible = showQualityPanel,
            enter = expandVertically(),
            exit = shrinkVertically(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 52.dp)
        ) {
            ExportQualityPanel(
                settings = project.settings,
                durationSec = project.durationSec,
                onUpdate = { newSettings -> commitEdit(project.copy(settings = newSettings)) }
            )
        }
    }
}

@Composable
private fun ToolChipButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFF171920),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, KlipsupColors.BorderSubtle),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, color = KlipsupColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

private fun formatMmSs(sec: Float): String {
    val s = sec.coerceAtLeast(0f).toInt()
    return String.format("%02d:%02d", s / 60, s % 60)
}
