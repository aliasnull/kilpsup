package app.aliasnull.klipsup.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.agent.ConnectionTestResult
import app.aliasnull.klipsup.agent.KlipsupAgentClient
import app.aliasnull.klipsup.data.AiProviderConfig
import app.aliasnull.klipsup.data.ProviderProtocol
import app.aliasnull.klipsup.ui.theme.KlipsupColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsHubScreen(
    activeProviderSummary: String,
    onOpenByok: () -> Unit,
    onOpenComingSoon: (String) -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = KlipsupColors.BgObsidian,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = KlipsupColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = KlipsupColors.TextPrimary)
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsRowCard(
                icon = Icons.Default.Key,
                title = "AI Providers (BYOK)",
                subtitle = activeProviderSummary,
                onClick = onOpenByok
            )
            SettingsRowCard(
                icon = Icons.Default.AutoAwesome,
                title = "Video Skills Manager",
                subtitle = "Install & toggle custom video skills (Coming in Milestone 3)",
                onClick = { onOpenComingSoon("Skills Manager") }
            )
            SettingsRowCard(
                icon = Icons.Default.Hub,
                title = "MCP Servers",
                subtitle = "Connect external HTTP/SSE & local MCP tools (Coming in Milestone 3)",
                onClick = { onOpenComingSoon("MCP Servers") }
            )
            SettingsRowCard(
                icon = Icons.Default.Memory,
                title = "Hardware & App Info",
                subtitle = "KLIPSUP v0.2.0-alpha · app.aliasnull.klipsup · WebGL2 GPU",
                onClick = { onOpenComingSoon("Hardware Accelerated WebGL2 Engine Active") }
            )
        }
    }
}

@Composable
private fun SettingsRowCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        color = KlipsupColors.SurfaceCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, KlipsupColors.BorderSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = KlipsupColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, color = KlipsupColors.TextSecondary, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = KlipsupColors.TextMuted)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ByokProvidersScreen(
    providers: List<AiProviderConfig>,
    activeProviderId: String,
    onSelectProvider: (String) -> Unit,
    onUpdateProvider: (AiProviderConfig) -> Unit,
    onAddCustomProvider: (AiProviderConfig) -> Unit,
    onDeleteProvider: (String) -> Unit,
    onBack: () -> Unit
) {
    var editingProvider by remember { mutableStateOf<AiProviderConfig?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = KlipsupColors.BgObsidian,
        topBar = {
            TopAppBar(
                title = { Text("AI Providers (BYOK)", color = KlipsupColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = KlipsupColors.TextPrimary)
                    }
                },
                actions = {
                    TextButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = KlipsupColors.AccentCyan)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Custom", color = KlipsupColors.AccentCyan, fontWeight = FontWeight.SemiBold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = KlipsupColors.SurfaceCard)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "Configure your API keys, fetch available models, save multiple models per provider, and test connections.",
                    color = KlipsupColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            items(providers, key = { it.id }) { provider ->
                val isActive = provider.id == activeProviderId
                Surface(
                    color = KlipsupColors.SurfaceCard,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isActive) KlipsupColors.AccentCyan else KlipsupColors.BorderSubtle
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectProvider(provider.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isActive) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isActive) KlipsupColors.AccentCyan else KlipsupColors.TextMuted
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(provider.name, color = KlipsupColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${provider.modelId.ifBlank { "No model" }} · ${if (provider.apiKey.isBlank()) "Key not set" else "Key saved"}",
                                        color = if (provider.apiKey.isBlank()) KlipsupColors.AccentAmber else KlipsupColors.AccentEmerald,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { editingProvider = provider }) {
                                    Text("Configure", color = KlipsupColors.AccentCyan, fontSize = 12.sp)
                                }
                                if (!provider.isBuiltIn) {
                                    IconButton(onClick = { onDeleteProvider(provider.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = KlipsupColors.DangerRed)
                                    }
                                }
                            }
                        }

                        // Quick Model Switcher Chips when multiple models saved
                        if (provider.savedModels.size > 1) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                provider.savedModels.forEach { m ->
                                    val selectedModel = m == provider.modelId
                                    Surface(
                                        color = if (selectedModel) KlipsupColors.AccentCyanDim.copy(alpha = 0.5f) else KlipsupColors.BgObsidian,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, if (selectedModel) KlipsupColors.AccentCyan else KlipsupColors.BorderSubtle),
                                        modifier = Modifier.clickable {
                                            onSelectProvider(provider.id)
                                            onUpdateProvider(provider.copy(modelId = m))
                                        }
                                    ) {
                                        Text(
                                            text = m,
                                            color = if (selectedModel) KlipsupColors.AccentCyan else KlipsupColors.TextSecondary,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingProvider?.let { current ->
        ProviderEditDialog(
            title = "Configure ${current.name}",
            initial = current,
            allowEditUrl = !current.isBuiltIn,
            onDismiss = { editingProvider = null },
            onSave = { updated ->
                onUpdateProvider(updated)
                editingProvider = null
            }
        )
    }

    if (showAddDialog) {
        ProviderEditDialog(
            title = "Add Custom OpenAI-Compatible Provider",
            initial = AiProviderConfig(
                name = "",
                baseUrl = "https://api.openai.com/v1",
                modelId = "",
                savedModels = emptyList(),
                apiKey = "",
                protocol = ProviderProtocol.OPENAI_COMPATIBLE,
                isBuiltIn = false
            ),
            allowEditUrl = true,
            onDismiss = { showAddDialog = false },
            onSave = { created ->
                onAddCustomProvider(created)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun ProviderEditDialog(
    title: String,
    initial: AiProviderConfig,
    allowEditUrl: Boolean,
    onDismiss: () -> Unit,
    onSave: (AiProviderConfig) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }
    var activeModel by remember { mutableStateOf(initial.modelId) }
    var newModelInput by remember { mutableStateOf("") }
    var savedModels by remember { mutableStateOf((initial.savedModels + initial.modelId).filter { it.isNotBlank() }.distinct()) }

    var fetchedModels by remember { mutableStateOf<List<String>>(emptyList()) }
    var isFetching by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val agentClient = remember { KlipsupAgentClient() }
    val scope = rememberCoroutineScope()

    fun buildDraft(): AiProviderConfig = initial.copy(
        name = name.ifBlank { "Custom Provider" },
        baseUrl = baseUrl.trim(),
        apiKey = apiKey.trim(),
        modelId = activeModel.trim().ifBlank { savedModels.firstOrNull().orEmpty() },
        savedModels = (savedModels + activeModel.trim()).filter { it.isNotBlank() }.distinct()
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KlipsupColors.SurfaceCard,
        title = { Text(title, color = KlipsupColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (allowEditUrl) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Provider Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base URL (OpenAI-Compatible)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Fetch Models + Test Connection Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isFetching) return@OutlinedButton
                            isFetching = true
                            statusBanner = null
                            scope.launch {
                                val res = agentClient.fetchModels(buildDraft())
                                isFetching = false
                                res.onSuccess { list ->
                                    fetchedModels = list
                                    statusBanner = true to "Fetched ${list.size} models — tap below to add"
                                }.onFailure { err ->
                                    statusBanner = false to (err.message ?: "Failed to fetch models")
                                }
                            }
                        },
                        border = BorderStroke(1.dp, KlipsupColors.AccentCyan),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isFetching) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = KlipsupColors.AccentCyan)
                        } else {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Fetch Models", color = KlipsupColors.AccentCyan, fontSize = 11.sp)
                    }

                    OutlinedButton(
                        onClick = {
                            if (isTesting) return@OutlinedButton
                            isTesting = true
                            statusBanner = null
                            scope.launch {
                                val result: ConnectionTestResult = agentClient.testConnection(buildDraft())
                                isTesting = false
                                statusBanner = result.ok to result.message
                            }
                        },
                        border = BorderStroke(1.dp, KlipsupColors.AccentEmerald),
                        modifier = Modifier.weight(1f)
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = KlipsupColors.AccentEmerald)
                        } else {
                            Icon(Icons.Default.NetworkCheck, contentDescription = null, tint = KlipsupColors.AccentEmerald, modifier = Modifier.size(15.dp))
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Test", color = KlipsupColors.AccentEmerald, fontSize = 11.sp)
                    }
                }

                // Status Banner
                statusBanner?.let { (ok, msg) ->
                    Surface(
                        color = if (ok) KlipsupColors.AccentEmeraldDim else KlipsupColors.DangerRed.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            color = if (ok) KlipsupColors.AccentEmerald else KlipsupColors.DangerRed,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                // Add Multiple Models Manually
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newModelInput,
                        onValueChange = { newModelInput = it },
                        label = { Text("Add Model ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val m = newModelInput.trim()
                            if (m.isNotBlank()) {
                                savedModels = (savedModels + m).distinct()
                                activeModel = m
                                newModelInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = KlipsupColors.AccentCyan, contentColor = KlipsupColors.BgObsidian)
                    ) {
                        Text("Add", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Saved Models List (Tap to set active, X to remove)
                if (savedModels.isNotEmpty()) {
                    Text("Saved Models (tap to activate):", color = KlipsupColors.TextSecondary, fontSize = 11.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        savedModels.forEach { m ->
                            val isSel = m == activeModel
                            Surface(
                                color = if (isSel) KlipsupColors.AccentCyanDim.copy(alpha = 0.45f) else KlipsupColors.BgObsidian,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, if (isSel) KlipsupColors.AccentCyan else KlipsupColors.BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activeModel = m }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = m,
                                        color = if (isSel) KlipsupColors.AccentCyan else KlipsupColors.TextPrimary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove model",
                                        tint = KlipsupColors.TextMuted,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                savedModels = savedModels.filterNot { it == m }
                                                if (activeModel == m) activeModel = savedModels.firstOrNull().orEmpty()
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                // Fetched Models Picker (Tap to add to savedModels)
                if (fetchedModels.isNotEmpty()) {
                    Text("Fetched Models (tap to add):", color = KlipsupColors.AccentCyan, fontSize = 11.sp)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        fetchedModels.take(30).forEach { fm ->
                            val already = fm in savedModels
                            Surface(
                                color = KlipsupColors.BgObsidian,
                                shape = RoundedCornerShape(7.dp),
                                border = BorderStroke(1.dp, if (already) KlipsupColors.AccentEmerald else KlipsupColors.BorderSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        savedModels = (savedModels + fm).distinct()
                                        activeModel = fm
                                    }
                            ) {
                                Text(
                                    text = if (already) "✓ $fm" else "+ $fm",
                                    color = if (already) KlipsupColors.AccentEmerald else KlipsupColors.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(buildDraft()) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KlipsupColors.AccentCyan,
                    contentColor = KlipsupColors.BgObsidian
                )
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = KlipsupColors.TextSecondary)
            }
        }
    )
}
