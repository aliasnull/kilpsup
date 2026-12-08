package app.aliasnull.klipsup.ui.editor

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.data.TimelineClip
import app.aliasnull.klipsup.data.TimelineTrack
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
    var currentTimeSec by remember { mutableFloatStateOf(0f) }
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showAddLayerDialog by remember { mutableStateOf(false) }

    val undoStack = remember(project.id) { mutableStateListOf<KlipsupProject>() }
    val redoStack = remember(project.id) { mutableStateListOf<KlipsupProject>() }

    fun commitEdit(next: KlipsupProject) {
        undoStack.add(project)
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
        onProjectChanged(next.copy(updatedAt = System.currentTimeMillis()))
    }

    val stageController = remember { StageController() }

    // Real Audio Playback via Android MediaPlayer synced to active Audio clip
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

    // Audio File Picker (imports real .mp3/.wav/.m4a into Audio track)
    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val audioTrack = project.tracks.firstOrNull { it.type == TrackType.AUDIO }
                ?: TimelineTrack(name = "Audio 1", type = TrackType.AUDIO)
            val newTracks = if (project.tracks.any { it.id == audioTrack.id }) project.tracks else project.tracks + audioTrack
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "audio_clip.mp3"
            val newClip = TimelineClip(
                trackId = audioTrack.id,
                trackType = TrackType.AUDIO,
                name = fileName,
                startSec = currentTimeSec,
                durationSec = 15f,
                mediaUri = uri.toString()
            )
            commitEdit(project.copy(tracks = newTracks, clips = project.clips + newClip))
            Toast.makeText(context, "Imported audio: $fileName", Toast.LENGTH_SHORT).show()
        }
    }

    // Overlay / Media File Picker (imports local video/image into Overlay track)
    val overlayPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val overlayTrack = project.tracks.firstOrNull { it.type == TrackType.OVERLAY }
                ?: TimelineTrack(name = "Overlay 1", type = TrackType.OVERLAY)
            val newTracks = if (project.tracks.any { it.id == overlayTrack.id }) project.tracks else project.tracks + overlayTrack
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "overlay_media"
            val newClip = TimelineClip(
                trackId = overlayTrack.id,
                trackType = TrackType.OVERLAY,
                name = fileName,
                startSec = currentTimeSec,
                durationSec = 6f,
                mediaUri = uri.toString()
            )
            commitEdit(project.copy(tracks = newTracks, clips = project.clips + newClip))
            Toast.makeText(context, "Added overlay: $fileName", Toast.LENGTH_SHORT).show()
        }
    }

    val activeCaption = remember(project.clips, currentTimeSec) {
        project.clips
            .filter { it.trackType == TrackType.TEXT && currentTimeSec >= it.startSec && currentTimeSec <= it.endSec }
            .joinToString("\n") { it.content.ifBlank { it.name } }
    }

    val activeAudioClip = remember(project.clips, currentTimeSec) {
        project.clips.firstOrNull {
            it.trackType == TrackType.AUDIO && it.mediaUri.isNotBlank() && currentTimeSec >= it.startSec && currentTimeSec <= it.endSec
        }
    }

    // Sync MediaPlayer with playhead & play/pause state
    LaunchedEffect(isPlaying, activeAudioClip?.mediaUri) {
        val clip = activeAudioClip
        if (isPlaying && clip != null) {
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
        val frameMs = (1000L / project.settings.fps.coerceIn(15, 60))
        while (isPlaying) {
            delay(frameMs)
            val next = currentTimeSec + (frameMs / 1000f)
            currentTimeSec = if (next >= project.durationSec) 0f else next
        }
    }

    fun handleManualTool(tool: String) {
        when (tool) {
            "+ Layer" -> showAddLayerDialog = true
            "Overlay" -> overlayPicker.launch(arrayOf("image/*", "video/*"))
            "Audio" -> audioPicker.launch(arrayOf("audio/*"))
            "Text" -> {
                val track = project.tracks.firstOrNull { it.type == TrackType.TEXT }
                    ?: TimelineTrack(name = "Text 1", type = TrackType.TEXT)
                val newTracks = if (project.tracks.any { it.id == track.id }) project.tracks else project.tracks + track
                val newClip = TimelineClip(
                    trackId = track.id,
                    trackType = TrackType.TEXT,
                    name = "Caption @ ${currentTimeSec.toInt()}s",
                    startSec = currentTimeSec,
                    durationSec = 4f,
                    content = "New Caption"
                )
                commitEdit(project.copy(tracks = newTracks, clips = project.clips + newClip))
                selectedClipId = newClip.id
            }
            "Split" -> {
                val clip = project.clips.find { it.id == selectedClipId }
                    ?: project.clips.firstOrNull { currentTimeSec > it.startSec + 0.3f && currentTimeSec < it.endSec - 0.3f }
                if (clip != null && currentTimeSec > clip.startSec + 0.2f && currentTimeSec < clip.endSec - 0.2f) {
                    val firstDur = currentTimeSec - clip.startSec
                    val secondDur = clip.durationSec - firstDur
                    val updated = project.clips.flatMap { c ->
                        if (c.id == clip.id) {
                            listOf(
                                c.copy(durationSec = firstDur),
                                TimelineClip(
                                    trackId = c.trackId,
                                    trackType = c.trackType,
                                    name = "${c.name}_part2",
                                    startSec = currentTimeSec,
                                    durationSec = secondDur,
                                    content = c.content,
                                    mediaUri = c.mediaUri
                                )
                            )
                        } else listOf(c)
                    }
                    commitEdit(project.copy(clips = updated))
                } else {
                    Toast.makeText(context, "Move playhead inside a clip to Split", Toast.LENGTH_SHORT).show()
                }
            }
            "Delete" -> {
                if (selectedClipId != null) {
                    commitEdit(project.copy(clips = project.clips.filterNot { it.id == selectedClipId }))
                    selectedClipId = null
                } else {
                    Toast.makeText(context, "Tap a clip on timeline to delete", Toast.LENGTH_SHORT).show()
                }
            }
            else -> {
                Toast.makeText(context, "$tool tool active — select a clip or ask Agent", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KlipsupColors.BgObsidian)
    ) {
        // 1. Clean Top Bar (Back, Title + Quality/Ratio dropdown, Export)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(KlipsupColors.SurfaceCard)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = KlipsupColors.TextPrimary)
                }
                Column(modifier = Modifier.padding(end = 6.dp)) {
                    Text(
                        text = project.title,
                        color = KlipsupColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = KlipsupColors.BgObsidian,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, KlipsupColors.BorderSubtle),
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clickable { showQualitySheet = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${project.settings.aspectRatio.w}:${project.settings.aspectRatio.h} · ${project.settings.summaryLabel}",
                                color = KlipsupColors.TextSecondary,
                                fontSize = 10.sp
                            )
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Quality", tint = KlipsupColors.TextSecondary, modifier = Modifier.size(13.dp))
                        }
                    }
                }
            }

            Surface(
                color = KlipsupColors.AccentCyan,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable { showQualitySheet = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Upload, contentDescription = null, tint = KlipsupColors.BgObsidian, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Export", color = KlipsupColors.BgObsidian, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Interconnected Full-Screen Launch Bar (Agent / Code / Browser / Terminal)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(KlipsupColors.BgObsidian)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WorkspaceLaunchButton("Agent", Icons.Default.AutoAwesome, onOpenAgent, Modifier.weight(1f))
            WorkspaceLaunchButton("Code", Icons.Default.Code, onOpenCode, Modifier.weight(1f))
            WorkspaceLaunchButton("Browser", Icons.Default.Language, onOpenBrowser, Modifier.weight(1f))
            WorkspaceLaunchButton("Terminal", Icons.Default.Terminal, onOpenTerminal, Modifier.weight(1f))
        }

        // 3. Full-Size Live WebGL2 Preview Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f)
        ) {
            StageView(
                controller = stageController,
                aspectRatio = project.settings.aspectRatio,
                sceneCode = project.sceneCode,
                activeCaption = activeCaption,
                currentTimeSec = currentTimeSec
            )
        }

        // 4. Center Transport Bar (Timecode | Undo · Play/Pause · Redo | Snap — NO duplicate slider!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(KlipsupColors.SurfaceCard)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${formatTime(currentTimeSec)} / ${formatTime(project.durationSec)}",
                color = KlipsupColors.TextSecondary,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )

            // Centered Undo · Play/Pause · Redo
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            redoStack.add(project)
                            onProjectChanged(prev)
                        }
                    },
                    enabled = undoStack.isNotEmpty(),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (undoStack.isNotEmpty()) KlipsupColors.TextPrimary else KlipsupColors.TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(KlipsupColors.AccentCyan)
                        .clickable { isPlaying = !isPlaying },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = KlipsupColors.BgObsidian,
                        modifier = Modifier.size(22.dp)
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
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (redoStack.isNotEmpty()) KlipsupColors.TextPrimary else KlipsupColors.TextMuted,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Surface(
                color = KlipsupColors.BgObsidian,
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(1.dp, KlipsupColors.BorderSubtle),
                modifier = Modifier.clickable {
                    stageController.snapFrame { dataUrl ->
                        val msg = if (dataUrl.startsWith("data:image")) "Snapped frame @ ${formatTime(currentTimeSec)}" else "Stage ready"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Snap", tint = KlipsupColors.TextPrimary, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Snap", color = KlipsupColors.TextPrimary, fontSize = 10.sp)
                }
            }
        }

        // 5. Interactive Draggable Multi-Track Timeline (Unlimited Dynamic Layers)
        MultiTrackTimeline(
            tracks = project.tracks,
            clips = project.clips,
            durationSec = project.durationSec,
            currentTimeSec = currentTimeSec,
            selectedClipId = selectedClipId,
            onSeek = {
                isPlaying = false
                currentTimeSec = it
            },
            onSelectClip = { selectedClipId = it },
            onAddLayerClick = { showAddLayerDialog = true },
            modifier = Modifier.weight(0.38f)
        )

        // 6. Scrollable Manual NLE Editing Toolbar
        ManualToolsBar(
            hasSelection = selectedClipId != null,
            onToolAction = { handleManualTool(it) }
        )
    }

    if (showAddLayerDialog) {
        AddLayerDialog(
            onAddLayer = { type ->
                val count = project.tracks.count { it.type == type } + 1
                val newTrack = TimelineTrack(name = "${type.label} $count", type = type)
                commitEdit(project.copy(tracks = project.tracks + newTrack))
            },
            onDismiss = { showAddLayerDialog = false }
        )
    }

    if (showQualitySheet) {
        QualitySettingsSheet(
            settings = project.settings,
            onUpdate = { newSettings -> commitEdit(project.copy(settings = newSettings)) },
            onDismiss = { showQualitySheet = false }
        )
    }
}

@Composable
private fun WorkspaceLaunchButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = KlipsupColors.SurfaceCard,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, KlipsupColors.BorderSubtle),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 7.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, color = KlipsupColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

private fun formatTime(sec: Float): String {
    val total = sec.coerceAtLeast(0f)
    val mins = (total / 60).toInt()
    val secs = (total % 60).toInt()
    val cs = ((total % 1f) * 100).toInt()
    return String.format("%02d:%02d.%02d", mins, secs, cs)
}
