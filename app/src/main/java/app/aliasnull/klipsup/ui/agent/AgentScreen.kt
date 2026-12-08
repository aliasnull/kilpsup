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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.agent.AgentSessionManager
import app.aliasnull.klipsup.agent.EffortLevel
import app.aliasnull.klipsup.agent.PermissionMode
import app.aliasnull.klipsup.data.AiProviderConfig
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.ui.theme.KlipsupColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentScreen(
    project: KlipsupProject,
    providers: List<AiProviderConfig>,
    activeProvider: AiProviderConfig,
    initialPrompt: String?,
    onClearInitialPrompt: () -> Unit,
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
    var showModelPicker by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val latestProject = remember { mutableStateOf(project) }
    latestProject.value = project

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            val p = initialPrompt
            onClearInitialPrompt()
            AgentSessionManager.sendUserPrompt(
                context = context,
                provider = activeProvider,
                getProject = { latestProject.value },
                updateProject = onProjectUpdated,
                appendTerminalLine = onAppendTerminalLine,
                userPrompt = p
            )
        }
    }

    Scaffold(
        containerColor = KlipsupColors.BgObsidian,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("KLIPSUP Agent", color = KlipsupColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${project.title} · $statusText",
                            color = if (isRunning) KlipsupColors.AccentAmber else KlipsupColors.AccentCyan,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = KlipsupColors.TextPrimary)
                    }
                },
                actions = {
                    IconButton(onClick = { AgentSessionManager.clearHistory() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear", tint = KlipsupColors.TextSecondary)
                    }
                    Surface(
                        color = KlipsupColors.AccentCyanDim.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, KlipsupColors.AccentCyan),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clickable(onClick = onOpenTimeline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Movie, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Timeline", color = KlipsupColors.AccentCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = KlipsupColors.SurfaceCard)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Agent Control Strip: Model Switcher | Reasoning Effort | Tool Permissions
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KlipsupColors.SurfaceCard)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Model Switcher
                ControlPill(
                    icon = Icons.Default.AutoAwesome,
                    label = activeProvider.modelId.ifBlank { activeProvider.name },
                    tint = KlipsupColors.AccentCyan,
                    onClick = { showModelPicker = true }
                )
                // Effort Cycle
                ControlPill(
                    icon = Icons.Default.Psychology,
                    label = "Effort: ${effort.label}",
                    tint = KlipsupColors.AccentAmber,
                    onClick = {
                        val next = when (effort) {
                            EffortLevel.LOW -> EffortLevel.MEDIUM
                            EffortLevel.MEDIUM -> EffortLevel.HIGH
                            EffortLevel.HIGH -> EffortLevel.LOW
                        }
                        AgentSessionManager.setEffort(next)
                    }
                )
                // Permission Mode Cycle
                ControlPill(
                    icon = Icons.Default.Security,
                    label = "Perms: ${permissionMode.label}",
                    tint = KlipsupColors.AccentEmerald,
                    onClick = {
                        val next = when (permissionMode) {
                            PermissionMode.ASK_RISKY -> PermissionMode.AUTO_SAFE
                            PermissionMode.AUTO_SAFE -> PermissionMode.FULL_AUTO
                            PermissionMode.FULL_AUTO -> PermissionMode.ASK_RISKY
                        }
                        AgentSessionManager.setPermissionMode(next)
                    }
                )
            }

            // Pending Tool Permission Approval Card
            pendingApproval?.let { req ->
                Surface(
                    color = KlipsupColors.AccentAmberDim,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, KlipsupColors.AccentAmber),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Permission Required: ${req.toolName}", color = KlipsupColors.AccentAmber, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(req.commandPreview, color = KlipsupColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { AgentSessionManager.respondApproval(true) },
                                colors = ButtonDefaults.buttonColors(containerColor = KlipsupColors.AccentEmerald, contentColor = KlipsupColors.BgObsidian)
                            ) {
                                Text("Allow", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { AgentSessionManager.respondApproval(false) },
                                border = BorderStroke(1.dp, KlipsupColors.DangerRed)
                            ) {
                                Text("Deny", color = KlipsupColors.DangerRed)
                            }
                        }
                    }
                }
            }

            // Messages & Tool Trace Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { entry ->
                    when (entry.role) {
                        "tool" -> {
                            val ok = entry.trace?.success ?: true
                            Surface(
                                color = KlipsupColors.BgObsidian,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (ok) KlipsupColors.AccentEmerald.copy(alpha = 0.5f) else KlipsupColors.DangerRed.copy(alpha = 0.6f)),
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
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Tool · ${entry.trace?.toolName ?: "action"}",
                                            color = if (ok) KlipsupColors.AccentEmerald else KlipsupColors.DangerRed,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(entry.text, color = KlipsupColors.TextSecondary, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                                    }
                                }
                            }
                        }
                        else -> {
                            val isUser = entry.role == "user"
                            Surface(
                                color = if (isUser) KlipsupColors.AccentCyanDim.copy(alpha = 0.35f) else KlipsupColors.SurfaceCard,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (isUser) KlipsupColors.AccentCyan else KlipsupColors.BorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isUser) KlipsupColors.AccentCyan else KlipsupColors.AccentEmerald)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isUser) "You" else "KLIPSUP Agent",
                                            color = if (isUser) KlipsupColors.AccentCyan else KlipsupColors.AccentEmerald,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(entry.text, color = KlipsupColors.TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KlipsupColors.SurfaceCard)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = { Text("Direct KLIPSUP Agent (code, ratio, layers, shell)...", color = KlipsupColors.TextMuted, fontSize = 12.sp) },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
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
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = if (isRunning) KlipsupColors.DangerRed else KlipsupColors.AccentCyan,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            if (isRunning) {
                                AgentSessionManager.cancelRun(context)
                            } else {
                                val text = promptInput.trim()
                                if (text.isNotEmpty()) {
                                    promptInput = ""
                                    AgentSessionManager.sendUserPrompt(
                                        context = context,
                                        provider = activeProvider,
                                        getProject = { latestProject.value },
                                        updateProject = onProjectUpdated,
                                        appendTerminalLine = onAppendTerminalLine,
                                        userPrompt = text
                                    )
                                }
                            }
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isRunning) {
                            Icon(Icons.Default.Stop, contentDescription = "Stop", tint = KlipsupColors.TextPrimary, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = KlipsupColors.BgObsidian, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }

    if (showModelPicker) {
        AlertDialog(
            onDismissRequest = { showModelPicker = false },
            containerColor = KlipsupColors.SurfaceCard,
            title = { Text("Switch Active Model", color = KlipsupColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    providers.forEach { prov ->
                        item {
                            Text(
                                text = "${prov.name} ${if (prov.apiKey.isBlank()) "(No Key)" else ""}",
                                color = KlipsupColors.AccentCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val models = (prov.savedModels + prov.modelId).filter { it.isNotBlank() }.distinct()
                        items(models) { m ->
                            val isSel = prov.id == activeProvider.id && m == activeProvider.modelId
                            Surface(
                                color = if (isSel) KlipsupColors.AccentCyanDim.copy(alpha = 0.5f) else KlipsupColors.BgObsidian,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isSel) KlipsupColors.AccentCyan else KlipsupColors.BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectProviderModel(prov.id, m)
                                        showModelPicker = false
                                    }
                            ) {
                                Text(
                                    text = m,
                                    color = if (isSel) KlipsupColors.AccentCyan else KlipsupColors.TextPrimary,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelPicker = false }) {
                    Text("Close", color = KlipsupColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun ControlPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Surface(
        color = KlipsupColors.BgObsidian,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, color = KlipsupColors.TextPrimary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
