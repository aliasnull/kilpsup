package app.aliasnull.klipsup.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class AspectRatioPreset(val label: String, val w: Int, val h: Int) {
    ORIGINAL("Original", 9, 16),
    PORTRAIT_9_16("9:16", 9, 16),
    LANDSCAPE_16_9("16:9", 16, 9),
    PORTRAIT_4_5("4:5", 4, 5),
    SQUARE_1_1("1:1", 1, 1)
}

enum class ResolutionPreset(val label: String, val shortEdge: Int) {
    SD_540("540P", 540),
    HD_720("720P", 720),
    FHD_1080("1080P", 1080),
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
    val exportFormat: String = "Video", // "Video" or "GIF"
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16,
    val resolution: ResolutionPreset = ResolutionPreset.FHD_1080,
    val fps: Int = 30,
    val bitrateMbps: Int = 20,
    val codec: String = "H.264"
) {
    val summaryLabel: String get() = resolution.label

    fun estimatedSizeLabel(durationSec: Float): String {
        val mb = (durationSec.coerceAtLeast(1f) * bitrateMbps) / 8f
        return if (mb >= 1024f) {
            String.format("Export video size is about %.1f GB", mb / 1024f)
        } else {
            String.format("Export video size is about %.0f MB", mb)
        }
    }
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
    val mediaUri: String = "",
    val isVideo: Boolean = false
) {
    val endSec: Float get() = startSec + durationSec
}

data class KlipsupProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val settings: VideoSettings = VideoSettings(),
    val durationSec: Float = 15f,
    val sceneCode: String = "",
    val tracks: List<TimelineTrack> = listOf(
        TimelineTrack(id = "main_track", name = "Main", type = TrackType.MEDIA)
    ),
    val clips: List<TimelineClip> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
)

fun createEmptyProject(title: String): KlipsupProject {
    return KlipsupProject(
        title = title,
        settings = VideoSettings(),
        durationSec = 15f,
        sceneCode = "",
        tracks = listOf(TimelineTrack(id = "main_track", name = "Main", type = TrackType.MEDIA)),
        clips = emptyList()
    )
}

class ProjectStore(context: Context) {
    private val file = File(context.filesDir, "klipsup_projects_v4.json")

    fun loadProjects(): List<KlipsupProject> {
        if (!file.exists()) return emptyList()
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
                    put("isVideo", c.isVideo)
                }
            )
        }
        return JSONObject().apply {
            put("id", p.id)
            put("title", p.title)
            put("exportFormat", p.settings.exportFormat)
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
                    name = t.optString("name", "Main"),
                    type = runCatching { TrackType.valueOf(t.getString("type")) }.getOrDefault(TrackType.MEDIA),
                    muted = t.optBoolean("muted", false),
                    locked = t.optBoolean("locked", false)
                )
            }
        } else listOf(TimelineTrack(id = "main_track", name = "Main", type = TrackType.MEDIA))

        val clipsArr = obj.optJSONArray("clips") ?: JSONArray()
        val clips = (0 until clipsArr.length()).map { idx ->
            val c = clipsArr.getJSONObject(idx)
            val tType = runCatching { TrackType.valueOf(c.getString("trackType")) }.getOrDefault(TrackType.MEDIA)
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
                mediaUri = c.optString("mediaUri", ""),
                isVideo = c.optBoolean("isVideo", false)
            )
        }
        return KlipsupProject(
            id = obj.optString("id", UUID.randomUUID().toString()),
            title = obj.optString("title", "Untitled"),
            settings = VideoSettings(
                exportFormat = obj.optString("exportFormat", "Video"),
                aspectRatio = runCatching { AspectRatioPreset.valueOf(obj.getString("aspectRatio")) }
                    .getOrDefault(AspectRatioPreset.PORTRAIT_9_16),
                resolution = runCatching { ResolutionPreset.valueOf(obj.getString("resolution")) }
                    .getOrDefault(ResolutionPreset.FHD_1080),
                fps = obj.optInt("fps", 30),
                bitrateMbps = obj.optInt("bitrateMbps", 20),
                codec = obj.optString("codec", "H.264")
            ),
            durationSec = obj.optDouble("durationSec", 15.0).toFloat(),
            sceneCode = obj.optString("sceneCode", ""),
            tracks = tracks,
            clips = clips,
            updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
        )
    }
}
