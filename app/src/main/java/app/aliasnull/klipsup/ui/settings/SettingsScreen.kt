package app.aliasnull.klipsup.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.data.AiProviderConfig
import app.aliasnull.klipsup.data.ProviderProtocol
import app.aliasnull.klipsup.ui.theme.KlipsupColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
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
                title = { Text("BYOK AI Providers", color = KlipsupColors.TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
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
                    text = "Set your own API key on any built-in provider, or add unlimited custom OpenAI-compatible endpoints (free tiers, local servers, proxies).",
                    color = KlipsupColors.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 6.dp)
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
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
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(provider.name, color = KlipsupColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${provider.modelId} · ${if (provider.apiKey.isBlank()) "Key not set" else "Key saved"}",
                                    color = if (provider.apiKey.isBlank()) KlipsupColors.AccentAmber else KlipsupColors.AccentEmerald,
                                    fontSize = 11.sp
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
    var modelId by remember { mutableStateOf(initial.modelId) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = KlipsupColors.SurfaceCard,
        title = { Text(title, color = KlipsupColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    value = modelId,
                    onValueChange = { modelId = it },
                    label = { Text("Model ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.ifBlank { "Custom Provider" },
                            baseUrl = baseUrl.trim(),
                            modelId = modelId.trim(),
                            apiKey = apiKey.trim()
                        )
                    )
                },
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
