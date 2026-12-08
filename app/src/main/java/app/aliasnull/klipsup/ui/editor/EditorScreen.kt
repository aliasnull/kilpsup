package app.aliasnull.klipsup.ui.editor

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.agent.AgentMessage
import app.aliasnull.klipsup.agent.KlipsupAgentClient
import app.aliasnull.klipsup.data.AiProviderConfig
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.data.TimelineClip
import app.aliasnull.klipsup.data.TrackType
import app.aliasnull.klipsup.ui.theme.KlipsupColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun EditorScreen(
    project: KlipsupProject,
    activeProvider: AiProviderConfig,
    initialPrompt: String?,
    onProjectChanged: (KlipsupProject) -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenCode: () -> Unit,
    onOpenTerminal: () -> Unit,
    onBack: () -> Unit
) {
    var isPlaying by remember { mutableStateOf(false) }
    var currentTimeSec by remember { mutableFloatStateOf(0f) }
    var selectedClipId by remember { mutableStateOf<String?>(null) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var agentExpanded by remember { mutableStateOf(false) }
    var agentStatus by remember { mutableStateOf("Synced scene_01.js to Timeline") }
    var promptInput by remember { mutableStateOf("") }
    var agentBusy by remember { mutableStateOf(false) }

    // Real Undo / Redo history stack for timeline, code, and settings edits
    val undoStack = remember(project.id) { mutableStateListOf<KlipsupProject>() }
    val redoStack = remember(project.id) { mutableStateListOf<KlipsupProject>() }

    fun commitEdit(next: KlipsupProject) {
        undoStack.add(project)
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
        onProjectChanged(next.copy(updatedAt = System.currentTimeMillis()))
    }

    val stageController = remember { StageController() }
    val agentClient = remember { KlipsupAgentClient() }
    val messages = remember {
        mutableStateListOf(
            AgentMessage("assistant", "KLIPSUP Agent ready (${activeProvider.name} · ${activeProvider.modelId}). Ask me to code WebGL scenes, set aspect ratio, or edit clips.")
        )
    }
    val scope = rememberCoroutineScope()

    val activeCaption = remember(project.clips, currentTimeSec) {
        project.clips
            .filter { it.trackType == TrackType.TEXT && currentTimeSec >= it.startSec && currentTimeSec <= it.endSec }
            .joinToString("\n") { it.content.ifBlank { it.name } }
    }

    LaunchedEffect(isPlaying, project.settings.fps) {
        val frameMs = (1000L / project.settings.fps.coerceIn(15, 60))
        while (isPlaying) {
            delay(frameMs)
            val next = currentTimeSec + (frameMs / 1000f)
            currentTimeSec = if (next >= project.durationSec) 0f else next
        }
    }

    fun sendToAgent(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || agentBusy) return
        promptInput = ""
        agentExpanded = true
        agentBusy = true
        agentStatus = "Thinking via ${activeProvider.name}..."
        messages.add(AgentMessage("user", clean))

        scope.launch {
            val res = agentClient.sendPrompt(activeProvider, project, messages.toList(), clean)
            agentBusy = false
            res.onSuccess { reply ->
                messages.add(reply)
                if (!reply.appliedCode.isNullOrBlank()) {
                    commitEdit(project.copy(sceneCode = reply.appliedCode))
                    agentStatus = "Applied new WebGL scene code to Stage"
                } else {
                    agentStatus = "Agent replied"
                }
            }.onFailure { err ->
                messages.add(AgentMessage("assistant", "Error: ${err.message}"))
                agentStatus = "Check BYOK API Key in Settings"
            }
        }
    }

    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            sendToAgent(initialPrompt)
        }
    }

    fun handleManualTool(tool: String) {
        when (tool) {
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
                                    trackType = c.trackType,
                                    name = "${c.name}_part2",
                                    startSec = currentTimeSec,
                                    durationSec = secondDur,
                                    content = c.content
                                )
                            )
                        } else listOf(c)
                    }
                    commitEdit(project.copy(clips = updated))
                    agentStatus = "Split ${clip.name} at ${formatTime(currentTimeSec)}"
                } else {
                    agentStatus = "Move playhead inside a clip to Split"
                }
            }
            "Text" -> {
                val newClip = TimelineClip(
                    trackType = TrackType.TEXT,
                    name = "Caption @ ${currentTimeSec.toInt()}s",
                    startSec = currentTimeSec,
                    durationSec = 4f,
                    content = "New Caption"
                )
                commitEdit(project.copy(clips = project.clips + newClip))
                selectedClipId = newClip.id
                agentStatus = "Added Text clip at ${formatTime(currentTimeSec)}"
            }
            "Delete" -> {
                if (selectedClipId != null) {
                    commitEdit(project.copy(clips = project.clips.filterNot { it.id == selectedClipId }))
                    selectedClipId = null
                    agentStatus = "Deleted selected clip"
                } else {
                    agentStatus = "Tap a clip on the timeline first"
                }
            }
            else -> {
                agentStatus = "$tool selected — use timeline or ask Agent"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KlipsupColors.BgObsidian)
    ) {
        // 1. Top Toolbar (Quality/FPS/Ratio dropdown, real Undo/Redo, Export)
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

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            redoStack.add(project)
                            onProjectChanged(prev)
                            agentStatus = "Undid last edit"
                        }
                    },
                    enabled = undoStack.isNotEmpty(),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (undoStack.isNotEmpty()) KlipsupColors.TextPrimary else KlipsupColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            val next = redoStack.removeAt(redoStack.lastIndex)
                            undoStack.add(project)
                            onProjectChanged(next)
                            agentStatus = "Redid edit"
                        }
                    },
                    enabled = redoStack.isNotEmpty(),
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (redoStack.isNotEmpty()) KlipsupColors.TextPrimary else KlipsupColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Surface(
                    color = KlipsupColors.AccentCyan,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.clickable { showQualitySheet = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, tint = KlipsupColors.BgObsidian, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export", color = KlipsupColors.BgObsidian, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Interconnected Full-Screen Launch Bar (Code / Browser / Terminal open in full screen!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(KlipsupColors.BgObsidian)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WorkspaceLaunchButton("Code", Icons.Default.Code, onOpenCode, Modifier.weight(1f))
            WorkspaceLaunchButton("Browser", Icons.Default.Language, onOpenBrowser, Modifier.weight(1f))
            WorkspaceLaunchButton("Terminal", Icons.Default.Terminal, onOpenTerminal, Modifier.weight(1f))
        }

        // 3. Dedicated Live WebGL2 Preview Stage (Always visible & full-sized!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (agentExpanded) 0.34f else 0.48f)
        ) {
            StageView(
                controller = stageController,
                aspectRatio = project.settings.aspectRatio,
                sceneCode = project.sceneCode,
                activeCaption = activeCaption,
                currentTimeSec = currentTimeSec
            )
        }

        // 4. Playback Bar + Snap Frame
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(KlipsupColors.SurfaceCard)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { isPlaying = !isPlaying }, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = KlipsupColors.TextPrimary
                )
            }
            Slider(
                value = currentTimeSec,
                onValueChange = {
                    isPlaying = false
                    currentTimeSec = it
                },
                valueRange = 0f..project.durationSec,
                colors = SliderDefaults.colors(
                    thumbColor = KlipsupColors.AccentCyan,
                    activeTrackColor = KlipsupColors.AccentCyan
                ),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${formatTime(currentTimeSec)} / ${formatTime(project.durationSec)}",
                color = KlipsupColors.TextSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Surface(
                color = KlipsupColors.BgObsidian,
                shape = RoundedCornerShape(7.dp),
                border = BorderStroke(1.dp, KlipsupColors.BorderSubtle),
                modifier = Modifier.clickable {
                    stageController.snapFrame { dataUrl ->
                        agentStatus = if (dataUrl.startsWith("data:image")) {
                            "Captured frame @ ${formatTime(currentTimeSec)} for Agent"
                        } else {
                            "Frame capture ready"
                        }
                    }
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = "Snap Frame", tint = KlipsupColors.TextPrimary, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Snap", color = KlipsupColors.TextPrimary, fontSize = 10.sp)
                }
            }
        }

        // 5. Multi-Track Timeline (or Expanded Agent Chat)
        if (agentExpanded) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.46f)
                    .background(KlipsupColors.BgObsidian)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    val isUser = msg.role == "user"
                    Surface(
                        color = if (isUser) KlipsupColors.AccentCyanDim.copy(alpha = 0.4f) else KlipsupColors.SurfaceCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (isUser) KlipsupColors.AccentCyan else KlipsupColors.BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = if (isUser) "You" else "KLIPSUP Agent",
                                color = if (isUser) KlipsupColors.AccentCyan else KlipsupColors.AccentEmerald,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(msg.text, color = KlipsupColors.TextPrimary, fontSize = 12.sp, lineHeight = 17.sp)
                        }
                    }
                }
            }
        } else {
            MultiTrackTimeline(
                clips = project.clips,
                durationSec = project.durationSec,
                currentTimeSec = currentTimeSec,
                selectedClipId = selectedClipId,
                onSeek = {
                    isPlaying = false
                    currentTimeSec = it
                },
                onSelectClip = { selectedClipId = it },
                modifier = Modifier.weight(0.32f)
            )
            ManualToolsBar(
                hasSelection = selectedClipId != null,
                onToolAction = { handleManualTool(it) }
            )
        }

        // 6. Agent Status Strip + Prompt Dock
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(KlipsupColors.SurfaceCard)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { agentExpanded = !agentExpanded }
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (agentBusy) KlipsupColors.AccentAmber else KlipsupColors.AccentCyan)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Agent · $agentStatus",
                        color = KlipsupColors.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (agentExpanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                    contentDescription = "Toggle Agent Drawer",
                    tint = KlipsupColors.TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = { Text("Ask Agent to edit, code, or animate...", color = KlipsupColors.TextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(17.dp))
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = KlipsupColors.BgObsidian,
                        unfocusedContainerColor = KlipsupColors.BgObsidian,
                        focusedBorderColor = KlipsupColors.AccentCyan,
                        unfocusedBorderColor = KlipsupColors.BorderSubtle,
                        focusedTextColor = KlipsupColors.TextPrimary,
                        unfocusedTextColor = KlipsupColors.TextPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = KlipsupColors.AccentCyan,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .size(46.dp)
                        .clickable { sendToAgent(promptInput) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (agentBusy) {
                            CircularProgressIndicator(color = KlipsupColors.BgObsidian, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = KlipsupColors.BgObsidian, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }

    if (showQualitySheet) {
        QualitySettingsSheet(
            settings = project.settings,
            onUpdate = { newSettings ->
                commitEdit(project.copy(settings = newSettings))
            },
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
            Spacer(modifier = Modifier.width(5.dp))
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
