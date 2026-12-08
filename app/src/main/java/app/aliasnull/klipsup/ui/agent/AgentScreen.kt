package app.aliasnull.klipsup.ui.agent

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.agent.AgentSessionManager
import app.aliasnull.klipsup.agent.EffortLevel
import app.aliasnull.klipsup.agent.PermissionMode
import app.aliasnull.klipsup.data.AiProviderConfig
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.ui.theme.KlipsupColors

private enum class AgentSheet { NONE, MODEL, EFFORT, PERMISSIONS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentScreen(
    project: KlipsupProject,
    providers: List<AiProviderConfig>,
    activeProvider: AiProviderConfig,
    onSelectProviderModel: (String, String) -> Unit,
    onProjectUpdated: (KlipsupProject) -> Unit,
    onAppendTerminalLine: (String) -> Unit,
    onOpenTimeline: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val messages by AgentSessionManager.messages.collectAsState()
    val isRunning by AgentSessionManager.isRunning.collectAsState()
    val statusText by AgentSessionManager.statusText.collectAsState()
    val effort by AgentSessionManager.effort.collectAsState()
    val permissionMode by AgentSessionManager.permissionMode.collectAsState()
    val pendingApproval by AgentSessionManager.pendingApproval.collectAsState()

    var promptInput by remember { mutableStateOf("") }
    var openSheet by remember { mutableStateOf(AgentSheet.NONE) }
    val listState = rememberLazyListState()
    val latestProject = remember { mutableStateOf(project) }
    latestProject.value = project

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    Scaffold(
        containerColor = KlipsupColors.BgObsidian,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("KLIPSUP Agent", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isRunning) statusText else project.title,
                            color = if (isRunning) KlipsupColors.AccentAmber else KlipsupColors.TextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    if (messages.isNotEmpty()) {
                        IconButton(onClick = { AgentSessionManager.clearHistory() }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear", tint = KlipsupColors.TextSecondary)
                        }
                    }
                    Surface(
                        color = KlipsupColors.SurfaceElevated,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, KlipsupColors.BorderSubtle),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .clickable(onClick = onOpenTimeline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Timeline", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = KlipsupColors.BgObsidian)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Pending Permission Approval Banner
            pendingApproval?.let { req ->
                Surface(
                    color = KlipsupColors.AccentAmberDim,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, KlipsupColors.AccentAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Approval Required · ${req.toolName}", color = KlipsupColors.AccentAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(req.commandPreview, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { AgentSessionManager.respondApproval(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = KlipsupColors.AccentEmerald, contentColor = KlipsupColors.BgObsidian)
                            ) { Text("Allow", fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = { AgentSessionManager.respondApproval(false) },
                                border = BorderStroke(1.dp, KlipsupColors.DangerRed)
                            ) { Text("Deny", color = KlipsupColors.DangerRed) }
                        }
                    }
                }
            }

            // Chat Canvas (Clean empty state OR live messages + tool traces)
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(KlipsupColors.AccentCyanDim.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text("KLIPSUP Agent", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Project: ${project.title}\nCode WebGL2 scenes, edit timeline clips, adjust ratio/FPS, or run shell tools.",
                            color = KlipsupColors.TextSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 19.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { entry ->
                        when (entry.role) {
                            "tool" -> {
                                val ok = entry.trace?.success ?: true
                                Surface(
                                    color = Color(0xFF12141A),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.5.dp, if (ok) KlipsupColors.AccentEmerald.copy(alpha = 0.5f) else KlipsupColors.DangerRed.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Build,
                                            contentDescription = null,
                                            tint = if (ok) KlipsupColors.AccentEmerald else KlipsupColors.DangerRed,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = entry.trace?.toolName ?: "tool",
                                                color = if (ok) KlipsupColors.AccentEmerald else KlipsupColors.DangerRed,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(entry.text, color = KlipsupColors.TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                        }
                                    }
                                }
                            }
                            "user" -> {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    Surface(
                                        color = KlipsupColors.SurfaceElevated,
                                        shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
                                        modifier = Modifier.fillMaxWidth(0.84f)
                                    ) {
                                        Text(
                                            text = entry.text,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                            else -> {
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                    Text(
                                        text = entry.text,
                                        color = KlipsupColors.TextPrimary,
                                        fontSize = 14.sp,
                                        lineHeight = 21.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Modern Unified Bottom Composer Card (Model, Effort, Permissions ALL inside composer!)
            Surface(
                color = KlipsupColors.SurfaceCard,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                border = BorderStroke(0.5.dp, KlipsupColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                        if (promptInput.isEmpty()) {
                            Text(
                                text = "Message KLIPSUP Agent...",
                                color = KlipsupColors.TextMuted,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it },
                            textStyle = TextStyle(color = Color.White, fontSize = 14.sp, lineHeight = 20.sp),
                            cursorBrush = SolidColor(KlipsupColors.AccentCyan),
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ComposerSelectorPill(
                                icon = Icons.Default.AutoAwesome,
                                label = activeProvider.modelId.substringAfterLast('/').ifBlank { activeProvider.name },
                                onClick = { openSheet = AgentSheet.MODEL }
                            )
                            ComposerSelectorPill(
                                icon = Icons.Default.Psychology,
                                label = effort.label,
                                onClick = { openSheet = AgentSheet.EFFORT }
                            )
                            ComposerSelectorPill(
                                icon = Icons.Default.Security,
                                label = permissionMode.label,
                                onClick = { openSheet = AgentSheet.PERMISSIONS }
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isRunning -> KlipsupColors.DangerRed
                                        promptInput.isNotBlank() -> KlipsupColors.AccentCyan
                                        else -> KlipsupColors.SurfaceElevated
                                    }
                                )
                                .clickable {
                                    if (isRunning) {
                                        AgentSessionManager.cancelRun(context)
                                    } else if (promptInput.isNotBlank()) {
                                        val msg = promptInput.trim()
                                        promptInput = ""
                                        AgentSessionManager.sendUserPrompt(
                                            context = context,
                                            provider = activeProvider,
                                            getProject = { latestProject.value },
                                            updateProject = onProjectUpdated,
                                            appendTerminalLine = onAppendTerminalLine,
                                            userPrompt = msg
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Default.Stop else Icons.AutoMirrored.Filled.Send,
                                contentDescription = if (isRunning) "Stop" else "Send",
                                tint = if (isRunning) Color.White else if (promptInput.isNotBlank()) KlipsupColors.BgObsidian else KlipsupColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Proper Material 3 Bottom Sheets (No blind tap-cycling!)
    when (openSheet) {
        AgentSheet.MODEL -> ModalBottomSheet(
            onDismissRequest = { openSheet = AgentSheet.NONE },
            containerColor = KlipsupColors.SurfaceCard
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                Text("Select Model", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    providers.forEach { prov ->
                        item {
                            Text(
                                text = "${prov.name}${if (prov.apiKey.isBlank()) " (Key not set)" else ""}",
                                color = KlipsupColors.AccentCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        val models = (prov.savedModels + prov.modelId).filter { it.isNotBlank() }.distinct()
                        items(models) { m ->
                            val selected = prov.id == activeProvider.id && m == activeProvider.modelId
                            SheetOptionRow(
                                title = m,
                                subtitle = prov.name,
                                selected = selected,
                                onClick = {
                                    onSelectProviderModel(prov.id, m)
                                    openSheet = AgentSheet.NONE
                                }
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        AgentSheet.EFFORT -> ModalBottomSheet(
            onDismissRequest = { openSheet = AgentSheet.NONE },
            containerColor = KlipsupColors.SurfaceCard
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Reasoning Effort", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                EffortLevel.entries.forEach { level ->
                    SheetOptionRow(
                        title = "${level.label} (${level.maxSteps} max steps)",
                        subtitle = level.instruction,
                        selected = effort == level,
                        onClick = {
                            AgentSessionManager.setEffort(level)
                            openSheet = AgentSheet.NONE
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        AgentSheet.PERMISSIONS -> ModalBottomSheet(
            onDismissRequest = { openSheet = AgentSheet.NONE },
            containerColor = KlipsupColors.SurfaceCard
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Tool Permissions", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                val descriptions = mapOf(
                    PermissionMode.ASK_RISKY to "Ask for Allow/Deny before running terminal shell commands.",
                    PermissionMode.AUTO_SAFE to "Auto-approve timeline, code, and safe project tools.",
                    PermissionMode.FULL_AUTO to "Run all tools autonomously including shell commands."
                )
                PermissionMode.entries.forEach { mode ->
                    SheetOptionRow(
                        title = mode.label,
                        subtitle = descriptions[mode].orEmpty(),
                        selected = permissionMode == mode,
                        onClick = {
                            AgentSessionManager.setPermissionMode(mode)
                            openSheet = AgentSheet.NONE
                        }
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        AgentSheet.NONE -> Unit
    }
}

@Composable
private fun ComposerSelectorPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        color = KlipsupColors.BgObsidian,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.5.dp, KlipsupColors.BorderSubtle),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(13.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = KlipsupColors.TextPrimary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = KlipsupColors.TextMuted, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun SheetOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) KlipsupColors.AccentCyanDim.copy(alpha = 0.35f) else KlipsupColors.BgObsidian,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) KlipsupColors.AccentCyan else KlipsupColors.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) KlipsupColors.AccentCyan else KlipsupColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = KlipsupColors.TextSecondary, fontSize = 11.sp)
            }
        }
    }
}
