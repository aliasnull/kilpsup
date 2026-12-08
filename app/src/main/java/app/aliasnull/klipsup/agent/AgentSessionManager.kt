package app.aliasnull.klipsup.agent

import android.content.Context
import app.aliasnull.klipsup.data.AiProviderConfig
import app.aliasnull.klipsup.data.AspectRatioPreset
import app.aliasnull.klipsup.data.KlipsupProject
import app.aliasnull.klipsup.data.ResolutionPreset
import app.aliasnull.klipsup.data.TimelineClip
import app.aliasnull.klipsup.data.TimelineTrack
import app.aliasnull.klipsup.data.TrackType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

enum class EffortLevel(val label: String, val maxSteps: Int, val instruction: String) {
    LOW("Low", 2, "Be concise and complete the task in minimal steps."),
    MEDIUM("Medium", 5, "Plan cleanly, inspect state if needed, and verify your changes."),
    HIGH("High", 8, "Think deeply step-by-step, build rich high-craft visuals and clean timeline structure.")
}

enum class PermissionMode(val label: String) {
    ASK_RISKY("Ask Shell"),
    AUTO_SAFE("Auto Safe"),
    FULL_AUTO("Full Auto")
}

data class ToolTrace(
    val toolName: String,
    val summary: String,
    val success: Boolean
)

data class AgentChatEntry(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: String, // "user", "assistant", "tool"
    val text: String,
    val trace: ToolTrace? = null
)

data class PendingApproval(
    val toolName: String,
    val commandPreview: String,
    val decision: CompletableDeferred<Boolean>
)

object AgentSessionManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = KlipsupAgentClient()
    private var activeJob: Job? = null

    private val _messages = MutableStateFlow<List<AgentChatEntry>>(
        listOf(
            AgentChatEntry(
                role = "assistant",
                text = "KLIPSUP Agent ready. I can code WebGL2 scenes, set aspect ratio/FPS, add layers & captions, edit the timeline, and run shell commands — even while the app runs in the background."
            )
        )
    )
    val messages: StateFlow<List<AgentChatEntry>> = _messages.asStateFlow()

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _statusText = MutableStateFlow("Idle")
    val statusText: StateFlow<String> = _statusText.asStateFlow()

    private val _effort = MutableStateFlow(EffortLevel.MEDIUM)
    val effort: StateFlow<EffortLevel> = _effort.asStateFlow()

    private val _permissionMode = MutableStateFlow(PermissionMode.ASK_RISKY)
    val permissionMode: StateFlow<PermissionMode> = _permissionMode.asStateFlow()

    private val _pendingApproval = MutableStateFlow<PendingApproval?>(null)
    val pendingApproval: StateFlow<PendingApproval?> = _pendingApproval.asStateFlow()

    fun setEffort(level: EffortLevel) { _effort.value = level }
    fun setPermissionMode(mode: PermissionMode) { _permissionMode.value = mode }

    fun respondApproval(allowed: Boolean) {
        val pending = _pendingApproval.value ?: return
        _pendingApproval.value = null
        pending.decision.complete(allowed)
    }

    fun clearHistory() {
        _messages.value = listOf(
            AgentChatEntry(role = "assistant", text = "Session cleared. Ready for your next video task.")
        )
    }

    fun cancelRun(context: Context) {
        activeJob?.cancel()
        activeJob = null
        _pendingApproval.value?.decision?.complete(false)
        _pendingApproval.value = null
        _isRunning.value = false
        _statusText.value = "Cancelled"
        AgentForegroundService.stop(context)
    }

    fun sendUserPrompt(
        context: Context,
        provider: AiProviderConfig,
        getProject: () -> KlipsupProject,
        updateProject: (KlipsupProject) -> Unit,
        appendTerminalLine: (String) -> Unit,
        userPrompt: String
    ) {
        val clean = userPrompt.trim()
        if (clean.isEmpty() || _isRunning.value) return

        _messages.value = _messages.value + AgentChatEntry(role = "user", text = clean)
        _isRunning.value = true
        _statusText.value = "Running via ${provider.name} (${_effort.value.label})..."
        AgentForegroundService.start(context, "Working on: ${clean.take(45)}")

        activeJob = scope.launch {
            try {
                runAgentLoop(context, provider, getProject, updateProject, appendTerminalLine, clean)
            } catch (e: Exception) {
                appendMsg(AgentChatEntry(role = "assistant", text = "Agent stopped: ${e.message}"))
            } finally {
                _isRunning.value = false
                _statusText.value = "Idle"
                AgentForegroundService.stop(context)
            }
        }
    }

    private suspend fun runAgentLoop(
        context: Context,
        provider: AiProviderConfig,
        getProject: () -> KlipsupProject,
        updateProject: (KlipsupProject) -> Unit,
        appendTerminalLine: (String) -> Unit,
        initialPrompt: String
    ) {
        val maxSteps = _effort.value.maxSteps
        var currentInput = buildToolSystemEnvelope(initialPrompt, getProject(), _effort.value)

        for (step in 1..maxSteps) {
            _statusText.value = "Step $step/$maxSteps · ${provider.modelId}"
            val historyForApi = _messages.value
                .filter { it.role == "user" || it.role == "assistant" }
                .takeLast(8)
                .map { AgentMessage(it.role, it.text) }

            val result = client.sendPrompt(provider, getProject(), historyForApi, currentInput)
            val reply = result.getOrElse { err ->
                appendMsg(AgentChatEntry(role = "assistant", text = "Error: ${err.message}"))
                return
            }

            val toolCalls = parseToolCalls(reply.text)
            val cleanProse = stripToolTags(reply.text).trim()

            // Fallback: if model output a ```javascript``` block directly without XML tool tag, apply it
            if (toolCalls.isEmpty() && !reply.appliedCode.isNullOrBlank()) {
                val p = getProject()
                updateProject(p.copy(sceneCode = reply.appliedCode, updatedAt = System.currentTimeMillis()))
                appendMsg(
                    AgentChatEntry(
                        role = "tool",
                        text = "Applied WebGL2 scene code to Stage",
                        trace = ToolTrace("update_scene_code", "Updated scene_01.js (${reply.appliedCode.length} chars)", true)
                    )
                )
            }

            if (cleanProse.isNotEmpty()) {
                appendMsg(AgentChatEntry(role = "assistant", text = cleanProse))
            }

            if (toolCalls.isEmpty()) {
                return
            }

            val observations = StringBuilder()
            for (call in toolCalls) {
                val toolName = call.optString("tool")
                val args = call.optJSONObject("args") ?: JSONObject()
                val (ok, output) = executeTool(context, toolName, args, getProject, updateProject, appendTerminalLine)
                appendMsg(
                    AgentChatEntry(
                        role = "tool",
                        text = output,
                        trace = ToolTrace(toolName, output.take(140), ok)
                    )
                )
                observations.append("Tool `$toolName` (${if (ok) "OK" else "ERR"}): $output\n")
            }

            currentInput = "Tool execution results:\n$observations\nContinue if more edits are needed, or give a concise final summary with NO tool tags."
        }
    }

    private suspend fun executeTool(
        context: Context,
        toolName: String,
        args: JSONObject,
        getProject: () -> KlipsupProject,
        updateProject: (KlipsupProject) -> Unit,
        appendTerminalLine: (String) -> Unit
    ): Pair<Boolean, String> {
        return when (toolName) {
            "update_scene_code" -> {
                val code = args.optString("code")
                if (code.isBlank()) return false to "Missing `code` argument"
                val p = getProject()
                updateProject(p.copy(sceneCode = code, updatedAt = System.currentTimeMillis()))
                true to "Updated WebGL2 Stage code (${code.length} chars)"
            }
            "set_video_settings" -> {
                val p = getProject()
                var s = p.settings
                val ratioStr = args.optString("aspectRatio")
                if (ratioStr.contains("16:9")) s = s.copy(aspectRatio = AspectRatioPreset.LANDSCAPE_16_9)
                else if (ratioStr.contains("9:16")) s = s.copy(aspectRatio = AspectRatioPreset.PORTRAIT_9_16)
                else if (ratioStr.contains("1:1")) s = s.copy(aspectRatio = AspectRatioPreset.SQUARE_1_1)

                val resStr = args.optString("resolution")
                if (resStr.contains("720")) s = s.copy(resolution = ResolutionPreset.HD_720)
                else if (resStr.contains("4K", true) || resStr.contains("2160")) s = s.copy(resolution = ResolutionPreset.UHD_4K)
                else if (resStr.contains("1080")) s = s.copy(resolution = ResolutionPreset.FHD_1080)

                val fps = args.optInt("fps", s.fps).coerceIn(24, 60)
                val bitrate = args.optInt("bitrateMbps", s.bitrateMbps).coerceIn(4, 50)
                val dur = args.optDouble("durationSec", p.durationSec.toDouble()).toFloat().coerceIn(5f, 600f)
                updateProject(p.copy(settings = s.copy(fps = fps, bitrateMbps = bitrate), durationSec = dur, updatedAt = System.currentTimeMillis()))
                true to "Set ${s.aspectRatio.label}, ${s.resolution.label}, ${fps}fps, ${bitrate}Mbps, ${dur.toInt()}s"
            }
            "timeline_add_layer" -> {
                val p = getProject()
                val typeStr = args.optString("type", "OVERLAY").uppercase()
                val type = runCatching { TrackType.valueOf(typeStr) }.getOrDefault(TrackType.OVERLAY)
                val name = args.optString("name", "${type.label} ${p.tracks.count { it.type == type } + 1}")
                val newTrack = TimelineTrack(name = name, type = type)
                updateProject(p.copy(tracks = p.tracks + newTrack, updatedAt = System.currentTimeMillis()))
                true to "Added layer '$name' (${type.label})"
            }
            "timeline_add_clip" -> {
                val p = getProject()
                val typeStr = args.optString("type", "TEXT").uppercase()
                val type = runCatching { TrackType.valueOf(typeStr) }.getOrDefault(TrackType.TEXT)
                val track = p.tracks.firstOrNull { it.type == type } ?: p.tracks.first()
                val clip = TimelineClip(
                    trackId = track.id,
                    trackType = type,
                    name = args.optString("name", "AI Clip"),
                    startSec = args.optDouble("startSec", 0.0).toFloat().coerceAtLeast(0f),
                    durationSec = args.optDouble("durationSec", 4.0).toFloat().coerceAtLeast(0.5f),
                    content = args.optString("content", "")
                )
                updateProject(p.copy(clips = p.clips + clip, updatedAt = System.currentTimeMillis()))
                true to "Added ${type.label} clip '${clip.name}' (${clip.startSec}s–${clip.endSec}s)"
            }
            "timeline_delete_clip" -> {
                val p = getProject()
                val query = args.optString("name")
                val remaining = p.clips.filterNot { it.name.equals(query, ignoreCase = true) || it.id == query }
                if (remaining.size == p.clips.size) return false to "Clip '$query' not found"
                updateProject(p.copy(clips = remaining, updatedAt = System.currentTimeMillis()))
                true to "Deleted clip '$query'"
            }
            "run_terminal" -> {
                val cmd = args.optString("command").trim()
                if (cmd.isBlank()) return false to "Missing `command`"
                if (_permissionMode.value == PermissionMode.ASK_RISKY) {
                    _statusText.value = "Waiting for permission: $cmd"
                    val deferred = CompletableDeferred<Boolean>()
                    _pendingApproval.value = PendingApproval("run_terminal", cmd, deferred)
                    val allowed = deferred.await()
                    if (!allowed) return false to "User denied terminal command: $cmd"
                }
                appendTerminalLine("$ $cmd")
                val out = withContext(Dispatchers.IO) {
                    runCatching {
                        val proc = ProcessBuilder("/system/bin/sh", "-c", cmd).redirectErrorStream(true).start()
                        val text = proc.inputStream.bufferedReader().readText()
                        proc.waitFor()
                        text.ifBlank { "(exit ${proc.exitValue()})" }
                    }.getOrElse { "Shell error: ${it.message}" }
                }
                appendTerminalLine(out.trimEnd())
                true to out.take(600)
            }
            else -> false to "Unknown tool: $toolName"
        }
    }

    private fun buildToolSystemEnvelope(prompt: String, p: KlipsupProject, effort: EffortLevel): String {
        return """
            [KLIPSUP AGENT MODE · Effort: ${effort.label}]
            ${effort.instruction}
            You can execute real app actions by outputting one or more blocks like:
            <klipsup_tool>{"tool":"TOOL_NAME","args":{...}}</klipsup_tool>

            Available tools:
            1. update_scene_code: {"code": "function render({ gl, canvas, time, width, height, caption, renderDefault }) { ... }"}
            2. set_video_settings: {"aspectRatio": "9:16"|"16:9"|"1:1", "resolution": "720p"|"1080p"|"4K", "fps": 24|30|60, "bitrateMbps": 16, "durationSec": 30}
            3. timeline_add_layer: {"type": "CODE_3D"|"MEDIA"|"OVERLAY"|"TEXT"|"AUDIO", "name": "Overlay 1"}
            4. timeline_add_clip: {"type": "TEXT"|"CODE_3D"|"OVERLAY"|"MEDIA"|"AUDIO", "name": "Intro Title", "startSec": 0, "durationSec": 4, "content": "Hello"}
            5. timeline_delete_clip: {"name": "Clip Name"}
            6. run_terminal: {"command": "ls -la"}

            Current tracks: ${p.tracks.joinToString { "${it.name}(${it.type.label})" }}
            User request: $prompt
        """.trimIndent()
    }

    private fun parseToolCalls(text: String): List<JSONObject> {
        val regex = Regex("<klipsup_tool>\\s*(\\{[\\s\\S]*?\\})\\s*</klipsup_tool>")
        return regex.findAll(text).mapNotNull { m ->
            runCatching { JSONObject(m.groupValues[1]) }.getOrNull()
        }.toList()
    }

    private fun stripToolTags(text: String): String {
        return text.replace(Regex("<klipsup_tool>[\\s\\S]*?</klipsup_tool>"), "").trim()
    }

    private fun appendMsg(entry: AgentChatEntry) {
        _messages.value = _messages.value + entry
    }
}
