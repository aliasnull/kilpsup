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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.data.ProjectStore
import app.aliasnull.klipsup.data.ProviderStore
import app.aliasnull.klipsup.data.VideoSettings
import app.aliasnull.klipsup.ui.editor.EditorScreen
import app.aliasnull.klipsup.ui.home.HomeScreen
import app.aliasnull.klipsup.ui.settings.SettingsScreen
import app.aliasnull.klipsup.ui.theme.KlipsupTheme

private enum class AppScreen { HOME, EDITOR, SETTINGS }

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
    var activeProjectId by remember { mutableStateOf<String?>(null) }
    var pendingPrompt by remember { mutableStateOf<String?>(null) }

    val activeProvider = providers.find { it.id == activeProviderId } ?: providers.first()
    val activeProject = projects.find { it.id == activeProjectId }

    when (screen) {
        AppScreen.HOME -> HomeScreen(
            projects = projects,
            activeProviderName = activeProvider.name,
            onCreateProject = { aspect, prompt ->
                val newProj = KlipsupProject(
                    title = "KLIPSUP_${projects.size + 1}",
                    settings = VideoSettings(aspectRatio = aspect)
                )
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
            onOpenSettings = { screen = AppScreen.SETTINGS },
            onQuickModuleClick = { module ->
                when (module) {
                    "Terminal", "Browser" -> {
                        val first = projects.firstOrNull()
                        if (first != null) {
                            activeProjectId = first.id
                            screen = AppScreen.EDITOR
                        }
                    }
                    else -> {
                        Toast.makeText(context, "$module manager coming in Milestone 2", Toast.LENGTH_SHORT).show()
                    }
                }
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
                    onBack = {
                        pendingPrompt = null
                        screen = AppScreen.HOME
                    }
                )
            }
        }

        AppScreen.SETTINGS -> SettingsScreen(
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
            onBack = { screen = AppScreen.HOME }
        )
    }
}
