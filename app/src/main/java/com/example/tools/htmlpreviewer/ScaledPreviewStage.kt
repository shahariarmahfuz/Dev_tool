package com.example.tools.htmlpreviewer

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CodeOff
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.DevKitMonoText
import com.example.ui.theme.DevKitTheme
import kotlinx.coroutines.delay

/**
 * Isolated Scaled Iframe Preview Stage.
 *
 * Hosts the user's HTML inside an isolated <iframe> via `srcdoc` sized to exact target CSS pixel
 * dimensions (e.g. 1440px x 900px) so media queries, flexbox/grid layouts, and vw/vh units behave
 * identically to a real browser. Applies `transform: scale(...)` with `transform-origin: top left`
 * in Fit mode, and 1:1 pannable viewport scrolling in 100% mode.
 */
@Composable
fun ScaledPreviewStage(
    state: HtmlPreviewerUiState,
    isDarkTheme: Boolean,
    onMetricsChanged: (width: Int, height: Int, scalePercent: Int) -> Unit,
    onLoadSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette

    // Wait for local storage hydration (~10ms) so WebView never cold-starts with stale preset state
    if (!state.isHydrated) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(palette.stageCanvas)
        )
        return
    }

    if (state.htmlCode.isBlank()) {
        EmptyPreviewPlaceholder(
            onLoadSample = onLoadSample,
            modifier = modifier
        )
        return
    }

    val latestMetricsCallback by rememberUpdatedState(onMetricsChanged)
    val runningOnEmulator = remember { isRunningOnEmulator() }
    var webViewGeneration by remember { mutableIntStateOf(0) }
    var crashCount by remember { mutableIntStateOf(0) }
    var useSoftwareLayer by remember { mutableStateOf(runningOnEmulator) }

    var webViewRef by remember { mutableStateOf<StageWebView?>(null) }
    var stageReady by remember { mutableStateOf(false) }
    var lastAppliedHtml by remember { mutableStateOf<String?>(null) }
    var lastAppliedRefreshToken by remember { mutableIntStateOf(-1) }

    // Allow manual refresh button to recover if renderer paused after repeated crashes
    LaunchedEffect(state.refreshToken) {
        if (crashCount >= MAX_AUTO_RECOVERIES) {
            crashCount = 0
            useSoftwareLayer = true
            stageReady = false
            lastAppliedHtml = null
            webViewGeneration++
        }
    }

    if (crashCount >= MAX_AUTO_RECOVERIES) {
        RendererRecoveryPlaceholder(
            onReload = {
                crashCount = 0
                useSoftwareLayer = true
                stageReady = false
                lastAppliedHtml = null
                webViewGeneration++
            },
            modifier = modifier
        )
        return
    }

    // Synchronize viewport size, zoom mode, and stage theme smoothly without reloading srcdoc
    LaunchedEffect(
        webViewGeneration,
        stageReady,
        state.isNative,
        state.viewportWidth,
        state.viewportHeight,
        state.zoomMode,
        isDarkTheme
    ) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!stageReady || wv.isSafelyDestroyed) return@LaunchedEffect
        val zoomActual = state.zoomMode == ZoomMode.ACTUAL_100
        val js = "if (typeof window.updateViewport === 'function') { " +
            "window.updateViewport(${state.isNative}, ${state.viewportWidth}, ${state.viewportHeight}, $zoomActual, $isDarkTheme); }"
        runCatching { wv.evaluateJavascript(js, null) }
    }

    // Synchronize normalized HTML content & explicit Refresh requests cleanly via UTF-8 Base64
    LaunchedEffect(webViewGeneration, stageReady, state.htmlCode, state.refreshToken) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (!stageReady || wv.isSafelyDestroyed) return@LaunchedEffect

        val forceReload = state.refreshToken != lastAppliedRefreshToken && lastAppliedRefreshToken != -1
        if (!forceReload && lastAppliedHtml != null && state.htmlCode != lastAppliedHtml) {
            delay(180)
        }
        if (wv.isSafelyDestroyed) return@LaunchedEffect

        val normalizedHtml = HtmlPreviewNormalizer.normalizeForPreview(state.htmlCode)
        val encoded = Base64.encodeToString(normalizedHtml.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        runCatching {
            if (forceReload) {
                wv.evaluateJavascript(
                    "if (typeof window.forceRefresh === 'function') { window.forceRefresh('$encoded'); }",
                    null
                )
            } else if (state.htmlCode != lastAppliedHtml) {
                wv.evaluateJavascript(
                    "if (typeof window.setHtmlContent === 'function') { window.setHtmlContent('$encoded'); }",
                    null
                )
            }
        }
        lastAppliedHtml = state.htmlCode
        lastAppliedRefreshToken = state.refreshToken
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.stageCanvas)
    ) {
        key(webViewGeneration) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("scaled_iframe_stage"),
                factory = { ctx ->
                    createStageWebView(
                        context = ctx,
                        initialDark = isDarkTheme,
                        initialIsNative = state.isNative,
                        initialWidth = state.viewportWidth,
                        initialHeight = state.viewportHeight,
                        initialZoomActual = state.zoomMode == ZoomMode.ACTUAL_100,
                        useSoftwareLayer = useSoftwareLayer,
                        onReady = { stageReady = true },
                        onMetrics = { w, h, pct -> latestMetricsCallback(w, h, pct) },
                        onRendererCrash = { crashedView ->
                            if (webViewRef === crashedView) {
                                webViewRef = null
                            }
                            stageReady = false
                            lastAppliedHtml = null
                            useSoftwareLayer = true
                            crashCount += 1
                            if (crashCount < MAX_AUTO_RECOVERIES) {
                                webViewGeneration += 1
                            }
                        }
                    ).also { created ->
                        webViewRef = created
                    }
                },
                onRelease = { view ->
                    if (webViewRef === view) {
                        webViewRef = null
                    }
                    stageReady = false
                    view.destroySafely()
                }
            )
        }

        // Subtle monochrome viewport size & scale badge (e.g., "1440 × 900 · 25%")
        val badgeText = if (state.isNative) {
            "Native · ${state.metrics.renderedWidth} × ${state.metrics.renderedHeight} · 100%"
        } else {
            "${state.viewportWidth} × ${state.viewportHeight} · ${state.metrics.scalePercent}%"
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(palette.canvas.copy(alpha = 0.94f))
                .border(1.dp, palette.border, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .testTag("viewport_scale_badge")
        ) {
            Text(
                text = badgeText,
                style = DevKitMonoText.badge,
                color = palette.inkPrimary
            )
        }
    }
}

private const val MAX_AUTO_RECOVERIES = 2

private class StageWebView(context: Context) : WebView(context) {
    @Volatile
    var isSafelyDestroyed: Boolean = false
        private set

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent?): Boolean {
        // Prevent horizontal drawer drag from stealing 2D panning inside the preview stage
        parent?.requestDisallowInterceptTouchEvent(true)
        return super.onTouchEvent(event)
    }

    fun destroySafely() {
        if (isSafelyDestroyed) return
        isSafelyDestroyed = true
        runCatching {
            stopLoading()
            webViewClient = WebViewClient()
            removeJavascriptInterface("AndroidStageBridge")
            (parent as? ViewGroup)?.removeView(this)
            removeAllViews()
            destroy()
        }
    }
}

@Composable
private fun EmptyPreviewPlaceholder(
    onLoadSample: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    val buttonShape = RoundedCornerShape(6.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.stageCanvas)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(palette.canvas)
                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.CodeOff,
                contentDescription = null,
                tint = palette.inkMuted,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.preview_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = palette.inkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.preview_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .clip(buttonShape)
                    .background(palette.activeFill)
                    .clickable(onClick = onLoadSample)
                    .padding(horizontal = 16.dp)
                    .testTag("empty_load_sample_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.action_load_sample_cta),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onActiveFill
                )
            }
        }
    }
}

@Composable
private fun RendererRecoveryPlaceholder(
    onReload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = DevKitTheme.palette
    val buttonShape = RoundedCornerShape(6.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.stageCanvas)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(palette.canvas)
                .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = palette.inkMuted,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.preview_crashed_title),
                style = MaterialTheme.typography.titleMedium,
                color = palette.inkPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.preview_crashed_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .clip(buttonShape)
                    .background(palette.activeFill)
                    .clickable(onClick = onReload)
                    .padding(horizontal = 16.dp)
                    .testTag("renderer_reload_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.action_reload_preview),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.onActiveFill
                )
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createStageWebView(
    context: Context,
    initialDark: Boolean,
    initialIsNative: Boolean,
    initialWidth: Int,
    initialHeight: Int,
    initialZoomActual: Boolean,
    useSoftwareLayer: Boolean,
    onReady: () -> Unit,
    onMetrics: (Int, Int, Int) -> Unit,
    onRendererCrash: (StageWebView) -> Unit
): StageWebView {
    val mainHandler = Handler(Looper.getMainLooper())
    val webView = StageWebView(context)

    webView.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )

    // Protect foreground WebView renderer from low-memory SIGKILL (code -1)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
    }

    // Use software compositing layer on virtual emulator GPUs or after renderer recovery
    if (useSoftwareLayer) {
        webView.setLayerType(View.LAYER_TYPE_SOFTWARE, null)
    }

    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        useWideViewPort = true
        loadWithOverviewMode = false
        setSupportZoom(false)
        builtInZoomControls = false
        displayZoomControls = false
        allowFileAccess = false
        allowContentAccess = false
        loadsImagesAutomatically = true
        blockNetworkImage = false
        blockNetworkLoads = false
        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        cacheMode = WebSettings.LOAD_DEFAULT
        // Present standard browser UA to avoid CDN or image-host WebView hotlink rejections
        userAgentString = userAgentString.replace("; wv", "")
    }

    webView.setBackgroundColor(if (initialDark) 0xFF050505.toInt() else 0xFFF3F3F3.toInt())

    webView.addJavascriptInterface(
        object {
            @JavascriptInterface
            fun onViewportMetrics(width: Int, height: Int, scalePercent: Int) {
                mainHandler.post {
                    if (!webView.isSafelyDestroyed) {
                        onMetrics(width, height, scalePercent)
                    }
                }
            }
        },
        "AndroidStageBridge"
    )

    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            super.onPageFinished(view, url)
            if (!webView.isSafelyDestroyed) {
                onReady()
            }
        }

        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            // Only keep top-level stage anchored to our local host; allow iframe resources freely
            if (request?.isForMainFrame != true) return false
            val url = request.url?.toString() ?: return false
            return !(url.startsWith("https://devkit.local") || url.startsWith("about:"))
        }

        override fun onRenderProcessGone(
            view: WebView?,
            detail: RenderProcessGoneDetail?
        ): Boolean {
            // Handle renderer crashes gracefully instead of letting Chromium terminate the app
            webView.destroySafely()
            mainHandler.post { onRendererCrash(webView) }
            return true
        }
    }

    webView.loadDataWithBaseURL(
        "https://devkit.local/",
        buildStageHostHtml(
            initialDark = initialDark,
            initialIsNative = initialIsNative,
            initialWidth = initialWidth,
            initialHeight = initialHeight,
            initialZoomActual = initialZoomActual
        ),
        "text/html",
        "UTF-8",
        null
    )

    return webView
}

private fun isRunningOnEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val product = Build.PRODUCT.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    val manufacturer = Build.MANUFACTURER.lowercase()
    val brand = Build.BRAND.lowercase()
    val device = Build.DEVICE.lowercase()

    return fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for") ||
        manufacturer.contains("genymotion") ||
        (brand.startsWith("generic") && device.startsWith("generic")) ||
        product.contains("sdk_gphone") ||
        product.contains("emulator") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("cutf")
}

private fun buildStageHostHtml(
    initialDark: Boolean,
    initialIsNative: Boolean,
    initialWidth: Int,
    initialHeight: Int,
    initialZoomActual: Boolean
): String {
    val initialThemeAttr = if (initialDark) "dark" else "light"
    return """
<!DOCTYPE html>
<html lang="en" data-theme="$initialThemeAttr">
<head>
  <meta charset="UTF-8" />
  <meta name="referrer" content="no-referrer" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <style>
    :root {
      --stage-bg: #f3f3f3;
      --stage-dot: #d8d8d8;
      --frame-border: #d4d4d4;
    }

    html[data-theme="dark"] {
      --stage-bg: #050505;
      --stage-dot: #1f1f1f;
      --frame-border: #2e2e2e;
    }

    * {
      box-sizing: border-box;
      margin: 0;
      padding: 0;
    }

    html, body {
      width: 100%;
      height: 100%;
      overflow: hidden;
      background: var(--stage-bg);
    }

    #stage {
      width: 100%;
      height: 100%;
      overflow: auto;
      -webkit-overflow-scrolling: touch;
      background-color: var(--stage-bg);
      background-image: radial-gradient(var(--stage-dot) 1px, transparent 1px);
      background-size: 16px 16px;
      display: flex;
      justify-content: center;
      align-items: flex-start;
      padding: 14px;
    }

    #stage.is-native {
      padding: 0;
      overflow: hidden;
      background-image: none;
    }

    #stage.is-actual {
      justify-content: flex-start;
      align-items: flex-start;
      padding: 14px;
    }

    #frame-shell {
      position: relative;
      flex: 0 0 auto;
      overflow: hidden;
      contain: layout paint;
      background: #ffffff;
      border: 1px solid var(--frame-border);
      border-radius: 2px;
    }

    #stage.is-native #frame-shell {
      width: 100% !important;
      height: 100% !important;
      border: none;
      border-radius: 0;
    }

    #preview-frame {
      display: block;
      border: 0;
      background: #ffffff;
      transform-origin: top left;
    }
  </style>
</head>
<body>
  <div id="stage">
    <div id="frame-shell">
      <iframe
        id="preview-frame"
        sandbox="allow-scripts allow-same-origin allow-forms allow-popups allow-modals allow-downloads"
        referrerpolicy="no-referrer"
        title="HTML Preview"
      ></iframe>
    </div>
  </div>

  <script>
    (function () {
      var stageEl = document.getElementById('stage');
      var shellEl = document.getElementById('frame-shell');
      var frameEl = document.getElementById('preview-frame');
      var rafId = 0;

      var state = {
        isNative: ${if (initialIsNative) "true" else "false"},
        width: $initialWidth,
        height: $initialHeight,
        zoomActual: ${if (initialZoomActual) "true" else "false"},
        isDark: ${if (initialDark) "true" else "false"}
      };

      function decodeBase64Utf8(b64) {
        var bin = atob(b64);
        var bytes = new Uint8Array(bin.length);
        for (var i = 0; i < bin.length; i++) {
          bytes[i] = bin.charCodeAt(i);
        }
        return new TextDecoder('utf-8').decode(bytes);
      }

      function reportMetrics(w, h, scalePct) {
        if (window.AndroidStageBridge && typeof window.AndroidStageBridge.onViewportMetrics === 'function') {
          window.AndroidStageBridge.onViewportMetrics(w, h, scalePct);
        }
      }

      function applyLayout() {
        var rect = stageEl.getBoundingClientRect();
        var stageW = Math.max(1, Math.floor(rect.width));
        var stageH = Math.max(1, Math.floor(rect.height));

        document.documentElement.setAttribute('data-theme', state.isDark ? 'dark' : 'light');

        if (state.isNative) {
          stageEl.classList.add('is-native');
          stageEl.classList.remove('is-actual');
          shellEl.style.width = '100%';
          shellEl.style.height = '100%';
          frameEl.style.width = '100%';
          frameEl.style.height = '100%';
          frameEl.style.transform = 'none';
          reportMetrics(stageW, stageH, 100);
          return;
        }

        stageEl.classList.remove('is-native');
        var pad = 28;
        var availW = Math.max(40, stageW - pad);
        var availH = Math.max(40, stageH - pad);

        var scale = state.zoomActual
          ? 1
          : Math.min(availW / state.width, availH / state.height, 1);

        var scaledW = Math.max(1, Math.round(state.width * scale));
        var scaledH = Math.max(1, Math.round(state.height * scale));

        var needsPanning = state.zoomActual && (scaledW > availW || scaledH > availH);
        stageEl.classList.toggle('is-actual', needsPanning);

        shellEl.style.width = scaledW + 'px';
        shellEl.style.height = scaledH + 'px';
        frameEl.style.width = state.width + 'px';
        frameEl.style.height = state.height + 'px';
        frameEl.style.transform = 'scale(' + scale + ')';

        reportMetrics(state.width, state.height, Math.max(1, Math.round(scale * 100)));
      }

      function scheduleLayout() {
        if (rafId) cancelAnimationFrame(rafId);
        rafId = requestAnimationFrame(function () {
          rafId = 0;
          applyLayout();
        });
      }

      window.setHtmlContent = function (b64) {
        var html = decodeBase64Utf8(b64);
        frameEl.srcdoc = html;
      };

      window.forceRefresh = function (b64) {
        var html = decodeBase64Utf8(b64);
        frameEl.srcdoc = '<!DOCTYPE html><html><body></body></html>';
        requestAnimationFrame(function () {
          frameEl.srcdoc = html;
        });
      };

      window.updateViewport = function (isNative, width, height, zoomActual, isDark) {
        state.isNative = !!isNative;
        state.width = Math.max(240, Number(width) || 390);
        state.height = Math.max(240, Number(height) || 844);
        state.zoomActual = !!zoomActual;
        state.isDark = !!isDark;
        applyLayout();
      };

      if (typeof ResizeObserver !== 'undefined') {
        var ro = new ResizeObserver(function () {
          scheduleLayout();
        });
        ro.observe(stageEl);
      } else {
        window.addEventListener('resize', scheduleLayout);
      }

      applyLayout();
    })();
  </script>
</body>
</html>
    """.trimIndent()
}
