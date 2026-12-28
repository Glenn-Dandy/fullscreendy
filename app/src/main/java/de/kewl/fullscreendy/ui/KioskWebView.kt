package de.kewl.fullscreendy.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import de.kewl.fullscreendy.diag.DiagLog
import de.kewl.fullscreendy.kiosk.KioskBus
import de.kewl.fullscreendy.kiosk.UiEvent
import kotlin.math.roundToInt

/** Login/Zertifikats-Einstellungen des gerade angezeigten Dashboards. */
data class DashboardAuth(
    /** Nur dieser Host bekommt Login, Zertifikatsausnahme und Mikrofon. */
    val host: String? = null,
    val user: String = "",
    val pass: String = "",
    val allowInvalidCerts: Boolean = false,
) {
    fun appliesTo(other: String?): Boolean =
        host != null && other != null && host == other.lowercase()
}

private val HOST = Regex("""^(?:[a-z][a-z0-9+.\-]*://)?(?:[^/?#@]*@)?(\[[^\]]+]|[^:/?#]+)""", RegexOption.IGNORE_CASE)

/** Host einer Adresse, auch ohne Schema und mit Zeichen, an denen java.net.URI scheitert. */
internal fun hostOf(url: String?): String? =
    url?.trim()?.let { HOST.find(it)?.groupValues?.get(1)?.lowercase() }

/** Hält eine Referenz auf die aktive WebView, damit Befehle sie steuern können. */
class WebController {
    var webView: WebView? = null
        internal set

    /**
     * Wird beim Dashboard-Wechsel aktualisiert und vom WebViewClient bei jeder
     * Anfrage frisch gelesen – so muss die WebView dafür nicht neu gebaut werden.
     */
    var auth: DashboardAuth = DashboardAuth()
        internal set

    /** Darf die geladene Seite das Mikrofon anfragen (getUserMedia)? */
    var webMicEnabled: Boolean = false
        internal set

    /** Zählt hoch, wenn die WebView neu gebaut werden muss (Prozess beendet). */
    var generation by mutableIntStateOf(0)
        internal set

    /** Die nächste fertige Seite ist eine Startseite: Verlauf davor verwerfen. */
    internal var resetHistory = false
    internal var historyReady = false

    internal fun load(web: WebView, url: String) {
        web.tag = url
        resetHistory = true
        historyReady = false
        web.loadUrl(url)
    }

    /** Zurück auf [url], falls im Dashboard weitergeklickt wurde. */
    fun returnTo(url: String) {
        val web = webView ?: return
        // Anderes Dashboard: das lädt KioskWebView beim Neuzeichnen selbst.
        if (web.tag == url && web.canGoBack()) load(web, url)
    }

    /** Eine Seite zurück; false, wenn die Startseite schon erreicht ist. */
    fun goBack(): Boolean {
        val web = webView ?: return false
        if (!web.canGoBack()) return false
        web.goBack()
        return true
    }

    fun reload() {
        webView?.post { webView?.reload() }
    }

    fun clearCache() {
        webView?.post { webView?.clearCache(true) }
    }
}

@Composable
fun rememberWebController(): WebController = remember { WebController() }

/**
 * JS-Schnittstelle für Dashboard-Seiten: `window.fullscreendy.…`
 *
 * Die Android-WebView bringt keine Web-Speech-Sprachausgabe mit (`speechSynthesis`
 * fehlt), deshalb reicht die Brücke den Text an den TtsManager des Dienstes weiter.
 * Nur mit @JavascriptInterface annotierte Methoden sind für die Seite sichtbar.
 */
class FullScreendyBridge {

    /** Text über die Android-Sprachausgabe sprechen. */
    @JavascriptInterface
    fun textToSpeech(text: String?) {
        val t = text?.trim().orEmpty()
        if (t.isNotEmpty()) KioskBus.sendUi(UiEvent.Speak(t))
    }

    /** Laufende Sprachausgabe abbrechen. */
    @JavascriptInterface
    fun stopSpeech() {
        KioskBus.sendUi(UiEvent.StopSpeech)
    }

    /** App-Version – auch als Erkennungsmerkmal für Skripte. */
    @JavascriptInterface
    fun getVersion(): String = de.kewl.fullscreendy.BuildConfig.VERSION_NAME
}

/**
 * SwipeRefresh, das nur auslöst, wenn die Zieh-Geste am Seitenanfang *beginnt*.
 *
 * Das Standardverhalten arbeitet mitten in der Geste: wer weit unten ist und nach
 * oben scrollt, löst beim Erreichen des Seitenanfangs sofort den Reload aus. Hier
 * wird beim Aufsetzen des Fingers einmal entschieden ("scharf gestellt") und die
 * Geste sonst komplett durchgereicht. Hochscrollen stoppt also am Seitenanfang;
 * erst ein neuer Zug von oben nach unten bringt den Lade-Kreis.
 */
private class TopPullRefreshLayout(context: Context) : SwipeRefreshLayout(context) {
    var target: WebView? = null

    private var armed = false

    private fun atTop(): Boolean = (target?.scrollY ?: 0) <= 0

    override fun canChildScrollUp(): Boolean = !atTop()

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) armed = atTop() && !isRefreshing
        if (!armed) return false
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!armed) return false
        return super.onTouchEvent(ev)
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun KioskWebView(
    url: String,
    controller: WebController,
    ignoreSystemFontScale: Boolean,
    zoomEnabled: Boolean,
    pullToRefresh: Boolean,
    auth: DashboardAuth = DashboardAuth(),
    webMicEnabled: Boolean = false,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val web = WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                webViewClient = object : WebViewClient() {
                    private var retry: Runnable? = null

                    private fun cancelRetry(view: WebView) {
                        retry?.let { view.removeCallbacks(it) }
                        retry = null
                    }

                    /** Server nicht erreichbar (WLAN, Neustart): von selbst wieder versuchen. */
                    private fun scheduleRetry(view: WebView) {
                        cancelRetry(view)
                        retry = Runnable { view.reload() }.also { view.postDelayed(it, RETRY_MS) }
                    }

                    override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                        cancelRetry(view)
                        controller.historyReady = true
                    }

                    override fun onReceivedError(
                        view: WebView, request: WebResourceRequest, error: WebResourceError
                    ) {
                        if (request.isForMainFrame && error.errorCode in RETRY_ERRORS) scheduleRetry(view)
                    }

                    override fun onReceivedHttpError(
                        view: WebView, request: WebResourceRequest, response: WebResourceResponse
                    ) {
                        if (request.isForMainFrame && response.statusCode in 502..504) scheduleRetry(view)
                    }

                    // Ohne diese Behandlung beendet Android die ganze App, wenn der
                    // WebView-Prozess stirbt (z. B. bei Speichermangel).
                    override fun onRenderProcessGone(
                        view: WebView, detail: RenderProcessGoneDetail
                    ): Boolean {
                        DiagLog.log("WebView", "Prozess beendet (Absturz=${detail.didCrash()}), wird neu gebaut")
                        cancelRetry(view)
                        if (controller.webView === view) controller.webView = null
                        // Kurz warten, damit eine dauerhaft abstürzende Seite nicht rotiert.
                        view.postDelayed({ controller.generation++ }, REBUILD_MS)
                        return true
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView, request: WebResourceRequest
                    ): Boolean = false

                    override fun onPageFinished(view: WebView, url: String) {
                        (view.parent as? SwipeRefreshLayout)?.isRefreshing = false
                        if (controller.resetHistory && controller.historyReady) {
                            controller.resetHistory = false
                            view.clearHistory()
                        }
                    }

                    // FHEM/Dashboard-Login per HTTP Basic Auth: sauberer als
                    // user:pass in der URL (die sonst im Klartext im MQTT-Reading landet).
                    // Werte kommen aus dem Controller, damit ein Dashboard-Wechsel
                    // ohne Neuaufbau der WebView greift.
                    override fun onReceivedHttpAuthRequest(
                        view: WebView,
                        handler: android.webkit.HttpAuthHandler,
                        host: String?,
                        realm: String?
                    ) {
                        val a = controller.auth
                        // Beim zweiten Versuch waren die Daten falsch: abbrechen statt endlos.
                        if (a.user.isNotBlank() && a.appliesTo(host) &&
                            handler.useHttpAuthUsernamePassword()
                        ) handler.proceed(a.user, a.pass)
                        else handler.cancel()
                    }

                    // Selbst-signierte/ungültige HTTPS-Zertifikate (z. B. FHEM lokal):
                    // nur laden, wenn der Nutzer es für dieses Dashboard bewusst erlaubt
                    // hat. Sonst Standard (Abbruch) – ein ungeprüftes proceed() wäre ein
                    // MITM-Risiko.
                    override fun onReceivedSslError(
                        view: WebView,
                        handler: android.webkit.SslErrorHandler,
                        error: android.net.http.SslError
                    ) {
                        val a = controller.auth
                        if (a.allowInvalidCerts && a.appliesTo(hostOf(error.url))) handler.proceed()
                        else handler.cancel()
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    // Ohne diese Behandlung lehnt die WebView jede getUserMedia-Anfrage
                    // still ab (NotAllowedError) – die Android-Berechtigung allein reicht
                    // nicht. Freigegeben wird nur das Mikrofon und nur, wenn der Nutzer
                    // es für Dashboard-Seiten erlaubt hat.
                    override fun onPermissionRequest(request: PermissionRequest) {
                        val wantsAudio = request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                        val micGranted = ContextCompat.checkSelfPermission(
                            ctx, android.Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        val trusted = controller.auth.appliesTo(request.origin.host)
                        if (controller.webMicEnabled && trusted && wantsAudio && micGranted) {
                            request.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
                        } else {
                            request.deny()
                        }
                    }
                }
                addJavascriptInterface(FullScreendyBridge(), "fullscreendy")
                // Schwarz statt Weiß während Lade-/Neuzeichnen-Lücken (kein weißer Blitz).
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    setSupportZoom(zoomEnabled)
                    builtInZoomControls = zoomEnabled
                    displayZoomControls = false
                    // Schrift unabhängig vom System-Zoom: fontScale rechnerisch ausgleichen.
                    textZoom = if (ignoreSystemFontScale) {
                        val fs = ctx.resources.configuration.fontScale
                        if (fs > 0f) (100f / fs).roundToInt() else 100
                    } else 100
                    cacheMode = WebSettings.LOAD_DEFAULT
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    // Doppelt gesichert zum Manifest-Schalter: keine Safe-Browsing-Abfrage
                    // bei Google für jede Dashboard-Adresse.
                    safeBrowsingEnabled = false
                }
                controller.webView = this
            }

            TopPullRefreshLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                addView(web)
                target = web
                isEnabled = pullToRefresh
                // Deutlich weiter ziehen als der 64-dp-Standard: kein Reload aus Versehen.
                setDistanceToTriggerSync((PULL_TRIGGER_DP * ctx.resources.displayMetrics.density).roundToInt())
                // Lade-Kreis sichtbar auf dunklem Dashboard-Hintergrund.
                setProgressBackgroundColorSchemeColor(0xFF202124.toInt())
                setColorSchemeColors(0xFF4C8DF6.toInt())
                setOnRefreshListener { web.reload() }
            }
        },
        update = { refresh ->
            refresh.isEnabled = pullToRefresh
            controller.auth = auth
            controller.webMicEnabled = webMicEnabled
            // WebView aus dem Controller nehmen (getChildAt(0) wäre der Lade-Kreis).
            controller.webView?.let { web ->
                if (web.tag != url) controller.load(web, url)
            }
        },
        onRelease = { refresh ->
            val web = (refresh as TopPullRefreshLayout).target
            if (controller.webView === web) controller.webView = null
            refresh.removeAllViews()
            web?.destroy()
        }
    )
}

/** Zieh-Weg bis zum Reload (Standard von SwipeRefreshLayout wären 64 dp). */
private const val PULL_TRIGGER_DP = 140f

/** Abstand der Versuche, wenn der Dashboard-Server nicht erreichbar ist. */
private const val RETRY_MS = 15_000L
private const val REBUILD_MS = 1_000L

private val RETRY_ERRORS = setOf(
    WebViewClient.ERROR_HOST_LOOKUP,
    WebViewClient.ERROR_CONNECT,
    WebViewClient.ERROR_TIMEOUT,
    WebViewClient.ERROR_IO,
    WebViewClient.ERROR_UNKNOWN,
)
