package app.aliasnull.klipsup.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class AspectRatioPreset(val label: String, val w: Int, val h: Int) {
    PORTRAIT_9_16("9:16 Short", 9, 16),
    LANDSCAPE_16_9("16:9 Video", 16, 9),
    SQUARE_1_1("1:1 Square", 1, 1)
}

enum class ResolutionPreset(val label: String, val shortEdge: Int) {
    HD_720("720p", 720),
    FHD_1080("1080p", 1080),
    UHD_4K("4K", 2160)
}

enum class TrackType(val label: String) {
    CODE_3D("3D"),
    MEDIA("Media"),
    TEXT("Text"),
    AUDIO("Audio")
}

data class VideoSettings(
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16,
    val resolution: ResolutionPreset = ResolutionPreset.FHD_1080,
    val fps: Int = 60,
    val bitrateMbps: Int = 16,
    val codec: String = "H.264"
) {
    val summaryLabel: String get() = "${resolution.label} · ${fps}fps"
}

data class TimelineClip(
    val id: String = UUID.randomUUID().toString(),
    val trackType: TrackType,
    val name: String,
    val startSec: Float,
    val durationSec: Float,
    val speed: Float = 1f,
    val content: String = ""
) {
    val endSec: Float get() = startSec + durationSec
}

data class KlipsupProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val settings: VideoSettings = VideoSettings(),
    val durationSec: Float = 30f,
    val sceneCode: String = DEFAULT_SCENE_CODE,
    val clips: List<TimelineClip> = defaultClips(),
    val updatedAt: Long = System.currentTimeMillis()
)

const val DEFAULT_SCENE_CODE = """// KLIPSUP Live WebGL2 Scene (scene_01.js)
// Edit here or ask the AI Agent to animate!
function render({ gl, canvas, time, renderDefault }) {
  // Uses built-in WebGL2 raymarched studio cube by default.
  // Replace with custom WebGL2 / Three.js / Canvas logic anytime.
  renderDefault(time);
}"""

fun defaultClips(): List<TimelineClip> = listOf(
    TimelineClip(
        trackType = TrackType.CODE_3D,
        name = "scene_01.js",
        startSec = 0f,
        durationSec = 12f,
        content = DEFAULT_SCENE_CODE
    ),
    TimelineClip(
        trackType = TrackType.CODE_3D,
        name = "cam_orbit.js",
        startSec = 12f,
        durationSec = 12f,
        content = DEFAULT_SCENE_CODE
    ),
    TimelineClip(
        trackType = TrackType.MEDIA,
        name = "broll_clouds.mp4",
        startSec = 0f,
        durationSec = 10f
    ),
    TimelineClip(
        trackType = TrackType.TEXT,
        name = "Why planes have...",
        startSec = 2f,
        durationSec = 8f,
        content = "Why planes have a tiny hole"
    ),
    TimelineClip(
        trackType = TrackType.AUDIO,
        name = "narration_vo.wav",
        startSec = 0f,
        durationSec = 24f
    )
)

class ProjectStore(context: Context) {
    private val file = File(context.filesDir, "klipsup_projects.json")

    fun loadProjects(): List<KlipsupProject> {
        if (!file.exists()) {
            val starter = listOf(
                KlipsupProject(
                    title = "Airplane_9x16",
                    settings = VideoSettings(AspectRatioPreset.PORTRAIT_9_16, ResolutionPreset.FHD_1080, 60, 16),
                    durationSec = 30f
                ),
                KlipsupProject(
                    title = "Mirai_Doc_Ch1",
                    settings = VideoSettings(AspectRatioPreset.LANDSCAPE_16_9, ResolutionPreset.UHD_4K, 30, 24),
                    durationSec = 60f
                )
            )
            saveProjects(starter)
            return starter
        }
        return runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i -> parseProject(arr.getJSONObject(i)) }
        }.getOrElse { emptyList() }
    }

    fun saveProjects(projects: List<KlipsupProject>) {
        val arr = JSONArray()
        projects.forEach { p -> arr.put(serializeProject(p)) }
        file.writeText(arr.toString(2))
    }

    private fun serializeProject(p: KlipsupProject): JSONObject {
        val clipsArr = JSONArray()
        p.clips.forEach { c ->
            clipsArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("trackType", c.trackType.name)
                    put("name", c.name)
                    put("startSec", c.startSec.toDouble())
                    put("durationSec", c.durationSec.toDouble())
                    put("speed", c.speed.toDouble())
                    put("content", c.content)
                }
            )
        }
        return JSONObject().apply {
            put("id", p.id)
            put("title", p.title)
            put("aspectRatio", p.settings.aspectRatio.name)
            put("resolution", p.settings.resolution.name)
            put("fps", p.settings.fps)
            put("bitrateMbps", p.settings.bitrateMbps)
            put("codec", p.settings.codec)
            put("durationSec", p.durationSec.toDouble())
            put("sceneCode", p.sceneCode)
            put("updatedAt", p.updatedAt)
            put("clips", clipsArr)
        }
    }

    private fun parseProject(obj: JSONObject): KlipsupProject {
        val clipsArr = obj.optJSONArray("clips") ?: JSONArray()
        val clips = (0 until clipsArr.length()).map { idx ->
            val c = clipsArr.getJSONObject(idx)
            TimelineClip(
                id = c.optString("id", UUID.randomUUID().toString()),
                trackType = runCatching { TrackType.valueOf(c.getString("trackType")) }.getOrDefault(TrackType.CODE_3D),
                name = c.optString("name", "Clip"),
                startSec = c.optDouble("startSec", 0.0).toFloat(),
                durationSec = c.optDouble("durationSec", 5.0).toFloat(),
                speed = c.optDouble("speed", 1.0).toFloat(),
                content = c.optString("content", "")
            )
        }
        return KlipsupProject(
            id = obj.optString("id", UUID.randomUUID().toString()),
            title = obj.optString("title", "Untitled"),
            settings = VideoSettings(
                aspectRatio = runCatching { AspectRatioPreset.valueOf(obj.getString("aspectRatio")) }
                    .getOrDefault(AspectRatioPreset.PORTRAIT_9_16),
                resolution = runCatching { ResolutionPreset.valueOf(obj.getString("resolution")) }
                    .getOrDefault(ResolutionPreset.FHD_1080),
                fps = obj.optInt("fps", 60),
                bitrateMbps = obj.optInt("bitrateMbps", 16),
                codec = obj.optString("codec", "H.264")
            ),
            durationSec = obj.optDouble("durationSec", 30.0).toFloat(),
            sceneCode = obj.optString("sceneCode", DEFAULT_SCENE_CODE),
            clips = clips,
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
        )
    }
}
