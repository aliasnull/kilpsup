package app.aliasnull.klipsup.ui.editor

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.aliasnull.klipsup.data.AspectRatioPreset
import app.aliasnull.klipsup.data.TimelineClip
import app.aliasnull.klipsup.ui.theme.KlipsupColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class StageController {
    internal var webView: WebView? = null

    fun seek(sec: Float) {
        webView?.evaluateJavascript("window.KLIPSUP_SEEK && window.KLIPSUP_SEEK($sec);", null)
    }

    fun setAspect(preset: AspectRatioPreset) {
        webView?.evaluateJavascript("window.KLIPSUP_SET_ASPECT && window.KLIPSUP_SET_ASPECT(${preset.w}, ${preset.h});", null)
    }

    fun setCaption(text: String) {
        val quoted = JSONObject.quote(text)
        webView?.evaluateJavascript("window.KLIPSUP_SET_CAPTION && window.KLIPSUP_SET_CAPTION($quoted);", null)
    }

    fun loadSceneCode(code: String) {
        val quoted = JSONObject.quote(code)
        webView?.evaluateJavascript("window.KLIPSUP_LOAD_CODE && window.KLIPSUP_LOAD_CODE($quoted);", null)
    }

    fun snapFrame(onResult: (String) -> Unit) {
        val wv = webView
        if (wv == null) {
            onResult("")
            return
        }
        wv.evaluateJavascript("window.KLIPSUP_SNAP_FRAME ? window.KLIPSUP_SNAP_FRAME() : '';") { raw ->
            onResult(raw?.trim('"').orEmpty())
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun StageView(
    controller: StageController,
    aspectRatio: AspectRatioPreset,
    sceneCode: String,
    activeMediaClip: TimelineClip?,
    activeOverlayClip: TimelineClip?,
    activeCaption: String,
    currentTimeSec: Float,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pageReady by remember { mutableStateOf(false) }

    val ratio = aspectRatio.w.toFloat() / aspectRatio.h.toFloat()

    // Load active photo or video frame from real content:// URI
    val mediaTimeBucket = if (activeMediaClip?.isVideo == true) ((currentTimeSec - activeMediaClip.startSec) * 4f).toInt() else 0
    val mediaBitmap by produceState<Bitmap?>(initialValue = null, activeMediaClip?.mediaUri, mediaTimeBucket) {
        val clip = activeMediaClip
        value = if (clip == null || clip.mediaUri.isBlank()) null else {
            loadClipBitmap(context, clip, currentTimeSec)
        }
    }

    val overlayBitmap by produceState<Bitmap?>(initialValue = null, activeOverlayClip?.mediaUri) {
        val clip = activeOverlayClip
        value = if (clip == null || clip.mediaUri.isBlank()) null else {
            loadClipBitmap(context, clip, currentTimeSec)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF07080A)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .aspectRatio(ratio, matchHeightConstraintsFirst = true)
                .background(Color.Black)
                .border(0.5.dp, KlipsupColors.BorderSubtle),
            contentAlignment = Alignment.Center
        ) {
            // Layer 1: WebGL2 / Code Stage (ONLY renders when user or agent wrote sceneCode!)
            if (sceneCode.isNotBlank()) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            setLayerType(View.LAYER_TYPE_HARDWARE, null)
                            setBackgroundColor(android.graphics.Color.BLACK)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = true
                                mediaPlaybackRequiresUserGesture = false
                                cacheMode = WebSettings.LOAD_DEFAULT
                            }
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    pageReady = true
                                    controller.setAspect(aspectRatio)
                                    controller.loadSceneCode(sceneCode)
                                    controller.seek(currentTimeSec)
                                }
                            }
                            controller.webView = this
                            loadUrl("file:///android_asset/stage_runtime.html")
                        }
                    }
                )
                LaunchedEffect(pageReady, aspectRatio) { if (pageReady) controller.setAspect(aspectRatio) }
                LaunchedEffect(pageReady, sceneCode) { if (pageReady) controller.loadSceneCode(sceneCode) }
                LaunchedEffect(pageReady, currentTimeSec) { if (pageReady) controller.seek(currentTimeSec) }
            }

            // Layer 2: Real Imported Photo / Video Frame
            if (mediaBitmap != null) {
                Image(
                    bitmap = mediaBitmap!!.asImageBitmap(),
                    contentDescription = activeMediaClip?.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (sceneCode.isBlank() && activeOverlayClip == null && activeCaption.isBlank()) {
                Text(
                    text = "Empty Canvas\nAdd media, overlay, or ask Agent",
                    color = KlipsupColors.TextMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }

            // Layer 3: Real Imported Overlay Image / Video Frame
            if (overlayBitmap != null) {
                Image(
                    bitmap = overlayBitmap!!.asImageBitmap(),
                    contentDescription = activeOverlayClip?.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize(0.65f)
                        .align(Alignment.Center)
                )
            }

            // Layer 4: Live Subtitle / Text Overlay
            if (activeCaption.isNotBlank()) {
                Text(
                    text = activeCaption,
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 22.dp)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

private suspend fun loadClipBitmap(context: Context, clip: TimelineClip, currentTimeSec: Float): Bitmap? =
    withContext(Dispatchers.IO) {
        val uri = runCatching { Uri.parse(clip.mediaUri) }.getOrNull() ?: return@withContext null
        if (clip.isVideo) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val timeUs = ((currentTimeSec - clip.startSec).coerceAtLeast(0f) * 1_000_000L).toLong()
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        } else {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            }.getOrNull()
        }
    }
