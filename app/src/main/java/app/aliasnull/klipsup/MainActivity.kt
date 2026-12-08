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
import app.aliasnull.klipsup.ui.editor.BrowserScreen
import app.aliasnull.klipsup.ui.editor.CodeEditorScreen
import app.aliasnull.klipsup.ui.editor.EditorScreen
import app.aliasnull.klipsup.ui.editor.TerminalScreen
import app.aliasnull.klipsup.ui.home.HomeScreen
import app.aliasnull.klipsup.ui.settings.ByokProvidersScreen
import app.aliasnull.klipsup.ui.settings.SettingsHubScreen
import app.aliasnull.klipsup.ui.theme.KlipsupTheme

private enum class AppScreen {
    HOME,
    EDITOR,
    BROWSER,
    CODE,
    TERMINAL,
    SETTINGS_HUB,
    BYOK_SETTINGS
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
    var activeProjectId by remember { mutableStateOf<String?>(null) }
    var pendingPrompt by remember { mutableStateOf<String?>(null) }

    // Shared interconnected state across Home, Timeline, Terminal, and Browser
    var sharedBrowserUrl by remember { mutableStateOf("https://threejs.org/examples/") }
    val sharedTerminalLines = remember {
        mutableStateListOf(
            "KLIPSUP Embedded Shell (Android sh)",
            "Shared across Home, Timeline, and AI Agent."
        )
    }

    val activeProvider = providers.find { it.id == activeProviderId } ?: providers.first()
    val activeProject = projects.find { it.id == activeProjectId }

    fun openIndividualScreen(target: AppScreen, from: AppScreen) {
        returnScreen = from
        screen = target
    }

    when (screen) {
        AppScreen.HOME -> HomeScreen(
            projects = projects,
            activeProviderLabel = "${activeProvider.name} · ${activeProvider.modelId.ifBlank { "No model" }}",
            onCreateProject = { prompt ->
                val newProj = KlipsupProject(title = "KLIPSUP_${projects.size + 1}")
                projects = listOf(newProj) + projects
                projectStore.saveProjects(projects)
                activeProjectId = newProj.id
                pendingPrompt = prompt
                screen = AppScreen.EDITOR
            },
            onOpenProject = { proj ->
                activeProjectId = proj.id
                pendingPrompt = null
                screen = AppScreen.EDITOR
            },
            onOpenSettingsHub = { screen = AppScreen.SETTINGS_HUB },
            onOpenTerminal = { openIndividualScreen(AppScreen.TERMINAL, AppScreen.HOME) },
            onOpenBrowser = { openIndividualScreen(AppScreen.BROWSER, AppScreen.HOME) },
            onQuickModuleClick = { module ->
                Toast.makeText(context, "$module manager coming in Milestone 3", Toast.LENGTH_SHORT).show()
            }
        )

        AppScreen.EDITOR -> {
            if (activeProject == null) {
                screen = AppScreen.HOME
            } else {
                EditorScreen(
                    project = activeProject,
                    activeProvider = activeProvider,
                    initialPrompt = pendingPrompt,
                    onProjectChanged = { updated ->
                        projects = projects.map { if (it.id == updated.id) updated else it }
                        projectStore.saveProjects(projects)
                    },
                    onOpenBrowser = { openIndividualScreen(AppScreen.BROWSER, AppScreen.EDITOR) },
                    onOpenCode = { openIndividualScreen(AppScreen.CODE, AppScreen.EDITOR) },
                    onOpenTerminal = { openIndividualScreen(AppScreen.TERMINAL, AppScreen.EDITOR) },
                    onBack = {
                        pendingPrompt = null
                        screen = AppScreen.HOME
                    }
                )
            }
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
            val proj = activeProject ?: projects.firstOrNull()
            if (proj == null) {
                screen = returnScreen
            } else {
                CodeEditorScreen(
                    projectTitle = proj.title,
                    code = proj.sceneCode,
                    onApplyAndBack = { newCode ->
                        val updated = proj.copy(sceneCode = newCode, updatedAt = System.currentTimeMillis())
                        projects = projects.map { if (it.id == updated.id) updated else it }
                        projectStore.saveProjects(projects)
                        screen = returnScreen
                    },
                    onBack = { screen = returnScreen }
                )
            }
        }

        AppScreen.SETTINGS_HUB -> SettingsHubScreen(
            activeProviderSummary = "Active: ${activeProvider.name} (${activeProvider.modelId.ifBlank { "None" }})",
            onOpenByok = { screen = AppScreen.BYOK_SETTINGS },
            onOpenComingSoon = { label ->
                Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
            },
            onBack = { screen = AppScreen.HOME }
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
