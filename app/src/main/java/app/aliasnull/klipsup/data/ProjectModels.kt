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
    OVERLAY("Overlay"),
    TEXT("Text"),
    AUDIO("Audio")
}

data class TimelineTrack(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: TrackType,
    val muted: Boolean = false,
    val locked: Boolean = false
)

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
    val trackId: String,
    val trackType: TrackType,
    val name: String,
    val startSec: Float,
    val durationSec: Float,
    val speed: Float = 1f,
    val content: String = "",
    val mediaUri: String = ""
) {
    val endSec: Float get() = startSec + durationSec
}

data class KlipsupProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val settings: VideoSettings = VideoSettings(),
    val durationSec: Float = 30f,
    val sceneCode: String = DEFAULT_SCENE_CODE,
    val tracks: List<TimelineTrack> = defaultTracks(),
    val clips: List<TimelineClip> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

const val DEFAULT_SCENE_CODE = """// KLIPSUP Live WebGL2 Scene (scene_01.js)
// Edit here or ask the AI Agent to animate!
function render({ gl, canvas, time, renderDefault }) {
  renderDefault(time);
}"""

fun defaultTracks(): List<TimelineTrack> = listOf(
    TimelineTrack(id = "track_3d_1", name = "3D 1", type = TrackType.CODE_3D),
    TimelineTrack(id = "track_media_1", name = "Media 1", type = TrackType.MEDIA),
    TimelineTrack(id = "track_text_1", name = "Text 1", type = TrackType.TEXT),
    TimelineTrack(id = "track_audio_1", name = "Audio 1", type = TrackType.AUDIO)
)

fun starterDemoProject(title: String, aspect: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16): KlipsupProject {
    val tracks = defaultTracks()
    return KlipsupProject(
        title = title,
        settings = VideoSettings(aspectRatio = aspect),
        durationSec = 30f,
        tracks = tracks,
        clips = listOf(
            TimelineClip(trackId = "track_3d_1", trackType = TrackType.CODE_3D, name = "scene_01.js", startSec = 0f, durationSec = 15f, content = DEFAULT_SCENE_CODE),
            TimelineClip(trackId = "track_text_1", trackType = TrackType.TEXT, name = "KLIPSUP Studio", startSec = 1f, durationSec = 6f, content = "KLIPSUP WebGL2 Studio")
        )
    )
}

fun freshBlankProject(title: String): KlipsupProject {
    val tracks = defaultTracks()
    return KlipsupProject(
        title = title,
        settings = VideoSettings(),
        durationSec = 30f,
        tracks = tracks,
        clips = listOf(
            TimelineClip(trackId = "track_3d_1", trackType = TrackType.CODE_3D, name = "scene_01.js", startSec = 0f, durationSec = 15f, content = DEFAULT_SCENE_CODE)
        )
    )
}

class ProjectStore(context: Context) {
    private val file = File(context.filesDir, "klipsup_projects_v2.json")

    fun loadProjects(): List<KlipsupProject> {
        if (!file.exists()) {
            val starter = listOf(
                starterDemoProject("Demo_9x16", AspectRatioPreset.PORTRAIT_9_16)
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
        val tracksArr = JSONArray()
        p.tracks.forEach { t ->
            tracksArr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("type", t.type.name)
                    put("muted", t.muted)
                    put("locked", t.locked)
                }
            )
        }
        val clipsArr = JSONArray()
        p.clips.forEach { c ->
            clipsArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("trackId", c.trackId)
                    put("trackType", c.trackType.name)
                    put("name", c.name)
                    put("startSec", c.startSec.toDouble())
                    put("durationSec", c.durationSec.toDouble())
                    put("speed", c.speed.toDouble())
                    put("content", c.content)
                    put("mediaUri", c.mediaUri)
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
            put("tracks", tracksArr)
            put("clips", clipsArr)
        }
    }

    private fun parseProject(obj: JSONObject): KlipsupProject {
        val tracksArr = obj.optJSONArray("tracks")
        val tracks = if (tracksArr != null && tracksArr.length() > 0) {
            (0 until tracksArr.length()).map { i ->
                val t = tracksArr.getJSONObject(i)
                TimelineTrack(
                    id = t.optString("id", UUID.randomUUID().toString()),
                    name = t.optString("name", "Layer"),
                    type = runCatching { TrackType.valueOf(t.getString("type")) }.getOrDefault(TrackType.MEDIA),
                    muted = t.optBoolean("muted", false),
                    locked = t.optBoolean("locked", false)
                )
            }
        } else defaultTracks()

        val clipsArr = obj.optJSONArray("clips") ?: JSONArray()
        val clips = (0 until clipsArr.length()).map { idx ->
            val c = clipsArr.getJSONObject(idx)
            val tType = runCatching { TrackType.valueOf(c.getString("trackType")) }.getOrDefault(TrackType.CODE_3D)
            val fallbackTrackId = tracks.firstOrNull { it.type == tType }?.id ?: tracks.first().id
            TimelineClip(
                id = c.optString("id", UUID.randomUUID().toString()),
                trackId = c.optString("trackId", fallbackTrackId).ifBlank { fallbackTrackId },
                trackType = tType,
                name = c.optString("name", "Clip"),
                startSec = c.optDouble("startSec", 0.0).toFloat(),
                durationSec = c.optDouble("durationSec", 5.0).toFloat(),
                speed = c.optDouble("speed", 1.0).toFloat(),
                content = c.optString("content", ""),
                mediaUri = c.optString("mediaUri", "")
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
            tracks = tracks,
            clips = clips,
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
        )
    }
}
