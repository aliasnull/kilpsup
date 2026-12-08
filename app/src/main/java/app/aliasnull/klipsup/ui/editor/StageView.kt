package app.aliasnull.klipsup.ui.editor

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import app.aliasnull.klipsup.data.AspectRatioPreset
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
    activeCaption: String,
    currentTimeSec: Float,
    modifier: Modifier = Modifier
) {
    var pageReady by remember { mutableStateOf(false) }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                setBackgroundColor(android.graphics.Color.parseColor("#090A0D"))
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
                        controller.setCaption(activeCaption)
                        controller.seek(currentTimeSec)
                    }
                }
                controller.webView = this
                loadUrl("file:///android_asset/stage_runtime.html")
            }
        }
    )

    LaunchedEffect(pageReady, aspectRatio) {
        if (pageReady) controller.setAspect(aspectRatio)
    }

    LaunchedEffect(pageReady, sceneCode) {
        if (pageReady) controller.loadSceneCode(sceneCode)
    }

    LaunchedEffect(pageReady, activeCaption) {
        if (pageReady) controller.setCaption(activeCaption)
    }

    LaunchedEffect(pageReady, currentTimeSec) {
        if (pageReady) controller.seek(currentTimeSec)
    }
}
