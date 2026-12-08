package app.aliasnull.klipsup

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.data.ProjectStore
import app.aliasnull.klipsup.data.ProviderStore
import app.aliasnull.klipsup.data.TimelineClip
import app.aliasnull.klipsup.data.TrackType
import app.aliasnull.klipsup.data.createEmptyProject
import app.aliasnull.klipsup.ui.agent.AgentScreen
import app.aliasnull.klipsup.ui.album.AlbumPickerScreen
import app.aliasnull.klipsup.ui.editor.BrowserScreen
import app.aliasnull.klipsup.ui.editor.CodeEditorScreen
import app.aliasnull.klipsup.ui.editor.EditorScreen
import app.aliasnull.klipsup.ui.editor.TerminalScreen
import app.aliasnull.klipsup.ui.home.HomeScreen
import app.aliasnull.klipsup.ui.settings.ByokProvidersScreen
import app.aliasnull.klipsup.ui.settings.HardwareSettingsScreen
import app.aliasnull.klipsup.ui.settings.SettingsHubScreen
import app.aliasnull.klipsup.ui.theme.KlipsupTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AppScreen {
    HOME,
    ALBUM_PICKER,
    EDITOR,
    AGENT,
    BROWSER,
    CODE,
    TERMINAL,
    SETTINGS_HUB,
    BYOK_SETTINGS,
    HARDWARE_SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KlipsupTheme {
                Box(modifier = Modifier.safeDrawingPadding()) {
                    KlipsupRoot()
                }
            }
        }
    }
}

@Composable
private fun KlipsupRoot() {
    val context = LocalContext.current
    val projectStore = remember { ProjectStore(context) }
    val providerStore = remember { ProviderStore(context) }

    var projects by remember { mutableStateOf(projectStore.loadProjects()) }
    var providers by remember { mutableStateOf(providerStore.loadProviders()) }
    var activeProviderId by remember { mutableStateOf(providerStore.getActiveProviderId()) }

    var screen by remember { mutableStateOf(AppScreen.HOME) }
    var returnScreen by remember { mutableStateOf(AppScreen.HOME) }
    var activeProjectId by remember { mutableStateOf(projects.firstOrNull()?.id) }

    var sharedBrowserUrl by remember { mutableStateOf("https://threejs.org/examples/") }
    val sharedTerminalLines = remember {
        mutableStateListOf(
            "KLIPSUP Embedded Shell (Android sh)"
        )
    }

    val activeProvider = providers.find { it.id == activeProviderId } ?: providers.first()
    val activeProject = projects.find { it.id == activeProjectId } ?: projects.firstOrNull()

    fun openIndividualScreen(target: AppScreen, from: AppScreen) {
        returnScreen = from
        screen = target
    }

    fun saveUpdatedProject(updated: KlipsupProject) {
        projects = projects.map { if (it.id == updated.id) updated else it }
        projectStore.saveProjects(projects)
    }

    fun nextProjectTitle(): String {
        val stamp = SimpleDateFormat("MMdd_HHmm", Locale.US).format(Date())
        return "KLIPSUP_$stamp"
    }

    when (screen) {
        AppScreen.HOME -> HomeScreen(
            projects = projects,
            onNewProjectClick = { screen = AppScreen.ALBUM_PICKER },
            onOpenProject = { proj ->
                activeProjectId = proj.id
                screen = AppScreen.EDITOR
            },
            onDeleteProject = { id ->
                projects = projects.filterNot { it.id == id }
                projectStore.saveProjects(projects)
                if (activeProjectId == id) activeProjectId = projects.firstOrNull()?.id
            },
            onOpenAgent = { openIndividualScreen(AppScreen.AGENT, AppScreen.HOME) },
            onOpenSettingsHub = { screen = AppScreen.SETTINGS_HUB },
            onOpenTerminal = { openIndividualScreen(AppScreen.TERMINAL, AppScreen.HOME) },
            onOpenBrowser = { openIndividualScreen(AppScreen.BROWSER, AppScreen.HOME) },
            onQuickModuleClick = { module ->
                Toast.makeText(context, "$module manager coming in Milestone 5", Toast.LENGTH_SHORT).show()
            }
        )

        AppScreen.ALBUM_PICKER -> AlbumPickerScreen(
            onCreateEmptyProject = {
                val emptyProj = createEmptyProject(nextProjectTitle())
                projects = listOf(emptyProj) + projects
                projectStore.saveProjects(projects)
                activeProjectId = emptyProj.id
                screen = AppScreen.EDITOR
            },
            onConfirmSelection = { selectedMedia ->
                var cursor = 0f
                val clips = selectedMedia.map { item ->
                    val dur = if (item.isVideo && item.durationMs > 0) (item.durationMs / 1000f).coerceIn(1f, 300f) else 4f
                    val clip = TimelineClip(
                        trackId = "main_track",
                        trackType = TrackType.MEDIA,
                        name = item.name,
                        startSec = cursor,
                        durationSec = dur,
                        mediaUri = item.uri.toString(),
                        isVideo = item.isVideo
                    )
                    cursor += dur
                    clip
                }
                val newProj = createEmptyProject(nextProjectTitle()).copy(
                    durationSec = cursor.coerceAtLeast(10f),
                    clips = clips
                )
                projects = listOf(newProj) + projects
                projectStore.saveProjects(projects)
                activeProjectId = newProj.id
                screen = AppScreen.EDITOR
            },
            onClose = { screen = AppScreen.HOME }
        )

        AppScreen.EDITOR -> {
            if (activeProject == null) {
                screen = AppScreen.HOME
            } else {
                EditorScreen(
                    project = activeProject,
                    onProjectChanged = ::saveUpdatedProject,
                    onOpenAgent = { openIndividualScreen(AppScreen.AGENT, AppScreen.EDITOR) },
                    onOpenBrowser = { openIndividualScreen(AppScreen.BROWSER, AppScreen.EDITOR) },
                    onOpenCode = { openIndividualScreen(AppScreen.CODE, AppScreen.EDITOR) },
                    onOpenTerminal = { openIndividualScreen(AppScreen.TERMINAL, AppScreen.EDITOR) },
                    onBack = { screen = AppScreen.HOME }
                )
            }
        }

        AppScreen.AGENT -> {
            val targetProj = activeProject ?: createEmptyProject(nextProjectTitle()).also { created ->
                projects = listOf(created) + projects
                projectStore.saveProjects(projects)
                activeProjectId = created.id
            }
            AgentScreen(
                project = targetProj,
                providers = providers,
                activeProvider = activeProvider,
                onSelectProviderModel = { provId, modelId ->
                    providers = providers.map { p -> if (p.id == provId) p.copy(modelId = modelId) else p }
                    providerStore.saveProviders(providers)
                    activeProviderId = provId
                    providerStore.setActiveProviderId(provId)
                },
                onProjectUpdated = ::saveUpdatedProject,
                onAppendTerminalLine = { line -> sharedTerminalLines.add(line) },
                onOpenTimeline = { screen = AppScreen.EDITOR },
                onBack = { screen = returnScreen }
            )
        }

        AppScreen.BROWSER -> BrowserScreen(
            initialUrl = sharedBrowserUrl,
            onUrlChanged = { sharedBrowserUrl = it },
            onBack = { screen = returnScreen }
        )

        AppScreen.TERMINAL -> TerminalScreen(
            lines = sharedTerminalLines,
            onBack = { screen = returnScreen }
        )

        AppScreen.CODE -> {
            val proj = activeProject
            if (proj == null) {
                screen = returnScreen
            } else {
                CodeEditorScreen(
                    projectTitle = proj.title,
                    code = proj.sceneCode,
                    onApplyAndBack = { newCode ->
                        saveUpdatedProject(proj.copy(sceneCode = newCode, updatedAt = System.currentTimeMillis()))
                        screen = returnScreen
                    },
                    onBack = { screen = returnScreen }
                )
            }
        }

        AppScreen.SETTINGS_HUB -> SettingsHubScreen(
            activeProviderSummary = "Active: ${activeProvider.name} (${activeProvider.modelId.ifBlank { "None" }})",
            onOpenByok = { screen = AppScreen.BYOK_SETTINGS },
            onOpenHardware = { screen = AppScreen.HARDWARE_SETTINGS },
            onBack = { screen = AppScreen.HOME }
        )

        AppScreen.HARDWARE_SETTINGS -> HardwareSettingsScreen(
            onBack = { screen = AppScreen.SETTINGS_HUB }
        )

        AppScreen.BYOK_SETTINGS -> ByokProvidersScreen(
            providers = providers,
            activeProviderId = activeProviderId,
            onSelectProvider = { id ->
                activeProviderId = id
                providerStore.setActiveProviderId(id)
            },
            onUpdateProvider = { updated ->
                providers = providers.map { if (it.id == updated.id) updated else it }
                providerStore.saveProviders(providers)
            },
            onAddCustomProvider = { created ->
                providers = providers + created
                providerStore.saveProviders(providers)
                activeProviderId = created.id
                providerStore.setActiveProviderId(created.id)
            },
            onDeleteProvider = { id ->
                providers = providers.filterNot { it.id == id }
                providerStore.saveProviders(providers)
                if (activeProviderId == id && providers.isNotEmpty()) {
                    activeProviderId = providers.first().id
                    providerStore.setActiveProviderId(activeProviderId)
                }
            },
            onBack = { screen = AppScreen.SETTINGS_HUB }
        )
    }
}
