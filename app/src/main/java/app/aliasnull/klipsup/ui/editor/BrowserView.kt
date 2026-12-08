package app.aliasnull.klipsup.ui.editor

import android.annotation.SuppressLint
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import app.aliasnull.klipsup.ui.theme.KlipsupColors

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserView(modifier: Modifier = Modifier) {
    var urlInput by remember { mutableStateOf("https://threejs.org/examples/") }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    Column(modifier = modifier.fillMaxSize().background(KlipsupColors.BgObsidian)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(KlipsupColors.SurfaceCard)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { webViewRef?.goBack() }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = KlipsupColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { webViewRef?.goForward() }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", tint = KlipsupColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { webViewRef?.reload() }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Refresh, contentDescription = "Reload", tint = KlipsupColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                textStyle = TextStyle(color = KlipsupColors.TextPrimary, fontSize = 12.sp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = {
                    val target = if (urlInput.startsWith("http")) urlInput else "https://$urlInput"
                    webViewRef?.loadUrl(target)
                }),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = KlipsupColors.BgObsidian,
                    unfocusedContainerColor = KlipsupColors.BgObsidian,
                    focusedBorderColor = KlipsupColors.AccentCyan,
                    unfocusedBorderColor = KlipsupColors.BorderSubtle
                ),
                modifier = Modifier.weight(1f)
            )
        }

        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    setLayerType(View.LAYER_TYPE_HARDWARE, null)
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (!url.isNullOrBlank()) urlInput = url
                        }
                    }
                    webViewRef = this
                    loadUrl(urlInput)
                }
            }
        )
    }
}
