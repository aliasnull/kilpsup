package app.aliasnull.klipsup.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.aliasnull.klipsup.data.AspectRatioPreset
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.ui.theme.KlipsupColors

@Composable
fun HomeScreen(
    projects: List<KlipsupProject>,
    activeProviderName: String,
    onCreateProject: (AspectRatioPreset, String?) -> Unit,
    onOpenProject: (KlipsupProject) -> Unit,
    onOpenSettings: () -> Unit,
    onQuickModuleClick: (String) -> Unit
) {
    var selectedAspect by remember { mutableStateOf(AspectRatioPreset.PORTRAIT_9_16) }
    var promptText by remember { mutableStateOf("") }
    var bottomTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = KlipsupColors.BgObsidian,
        bottomBar = {
            NavigationBar(
                containerColor = KlipsupColors.SurfaceCard,
                tonalElevation = 0.dp
            ) {
                val navItems = listOf(
                    Triple("Home", Icons.Default.Home, 0),
                    Triple("Skills", Icons.Default.AutoAwesome, 1),
                    Triple("MCP", Icons.Default.Hub, 2),
                    Triple("Settings", Icons.Default.Settings, 3)
                )
                navItems.forEach { (label, icon, idx) ->
                    NavigationBarItem(
                        selected = bottomTab == idx,
                        onClick = {
                            if (idx == 3) onOpenSettings()
                            else if (idx == 1) onQuickModuleClick("Skills")
                            else if (idx == 2) onQuickModuleClick("MCP")
                            else bottomTab = idx
                        },
                        icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                        label = { Text(label, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = KlipsupColors.AccentCyan,
                            selectedTextColor = KlipsupColors.AccentCyan,
                            unselectedIconColor = KlipsupColors.TextSecondary,
                            unselectedTextColor = KlipsupColors.TextSecondary,
                            indicatorColor = KlipsupColors.AccentCyanDim.copy(alpha = 0.35f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(KlipsupColors.AccentCyanDim),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = "KLIPSUP",
                            tint = KlipsupColors.AccentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "KLIPSUP",
                        color = KlipsupColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = KlipsupColors.AccentEmeraldDim,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, KlipsupColors.AccentEmerald.copy(alpha = 0.4f)),
                        modifier = Modifier.clickable { onQuickModuleClick("MCP") }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(KlipsupColors.AccentEmerald)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("MCP", color = KlipsupColors.AccentEmerald, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = KlipsupColors.TextSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Hero New Project Card
            Surface(
                color = KlipsupColors.SurfaceCard,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, KlipsupColors.BorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCreateProject(selectedAspect, null) },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("New Project", color = KlipsupColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "Agent: $activeProviderName",
                                color = KlipsupColors.TextSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Surface(
                            color = KlipsupColors.AccentCyan,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Create",
                                color = KlipsupColors.BgObsidian,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Aspect Ratio Pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FormatChip(
                            label = "9:16 Short",
                            icon = Icons.Default.Smartphone,
                            selected = selectedAspect == AspectRatioPreset.PORTRAIT_9_16,
                            onClick = { selectedAspect = AspectRatioPreset.PORTRAIT_9_16 }
                        )
                        FormatChip(
                            label = "16:9 Video",
                            icon = Icons.Default.Videocam,
                            selected = selectedAspect == AspectRatioPreset.LANDSCAPE_16_9,
                            onClick = { selectedAspect = AspectRatioPreset.LANDSCAPE_16_9 }
                        )
                        FormatChip(
                            label = "1:1 Code",
                            icon = Icons.Default.ViewInAr,
                            selected = selectedAspect == AspectRatioPreset.SQUARE_1_1,
                            onClick = { selectedAspect = AspectRatioPreset.SQUARE_1_1 }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Quick AI Prompt Starter
                    OutlinedTextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = {
                            Text("Ask Agent to create a video...", color = KlipsupColors.TextMuted, fontSize = 13.sp)
                        },
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val p = promptText.trim()
                                    promptText = ""
                                    onCreateProject(selectedAspect, p.ifBlank { null })
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Start", tint = KlipsupColors.AccentCyan, modifier = Modifier.size(18.dp))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = KlipsupColors.BgObsidian,
                            unfocusedContainerColor = KlipsupColors.BgObsidian,
                            focusedBorderColor = KlipsupColors.AccentCyan,
                            unfocusedBorderColor = KlipsupColors.BorderSubtle,
                            focusedTextColor = KlipsupColors.TextPrimary,
                            unfocusedTextColor = KlipsupColors.TextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Studio Modules Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickModulePill("Skills", Icons.Default.AutoAwesome) { onQuickModuleClick("Skills") }
                QuickModulePill("MCP", Icons.Default.Hub) { onQuickModuleClick("MCP") }
                QuickModulePill("Terminal", Icons.Default.Terminal) { onQuickModuleClick("Terminal") }
                QuickModulePill("Browser", Icons.Default.Language) { onQuickModuleClick("Browser") }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Projects", color = KlipsupColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("${projects.size} total", color = KlipsupColors.TextSecondary, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(projects, key = { it.id }) { project ->
                    ProjectCard(project = project, onClick = { onOpenProject(project) })
                }
            }
        }
    }
}

@Composable
private fun FormatChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val border = if (selected) KlipsupColors.AccentCyan else KlipsupColors.BorderSubtle
    val bg = if (selected) KlipsupColors.AccentCyanDim.copy(alpha = 0.4f) else KlipsupColors.BgObsidian
    val fg = if (selected) KlipsupColors.AccentCyan else KlipsupColors.TextPrimary

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun QuickModulePill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(KlipsupColors.SurfaceCard)
            .border(1.dp, KlipsupColors.BorderSubtle, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = KlipsupColors.TextPrimary, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, color = KlipsupColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun ProjectCard(
    project: KlipsupProject,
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
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF142430), Color(0xFF0E1117), Color(0xFF1B1E28))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = KlipsupColors.AccentCyan, modifier = Modifier.size(20.dp))
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = "${project.durationSec.toInt()}s",
                        color = KlipsupColors.TextPrimary,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = project.title,
                    color = KlipsupColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${project.settings.aspectRatio.label} · ${project.settings.summaryLabel}",
                    color = KlipsupColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
