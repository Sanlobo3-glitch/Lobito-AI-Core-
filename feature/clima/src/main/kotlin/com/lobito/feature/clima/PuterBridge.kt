package com.lobito.feature.clima

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import android.webkit.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * PuterBridge — WebView oculto como motor Puter.js
 *
 * Arquitectura:
 *   Kotlin → evaluateJavascript("llamarCerebro(...)") → puter.ai.chat()
 *   JavaScript → LobitoAndroid.onPuterResponse(...) → Kotlin callback
 *
 * El WebView corre headless (sin UI). Solo procesa JS.
 * Puter.js se carga desde CDN una sola vez al inicializar.
 */
@SuppressLint("SetJavaScriptEnabled")
class PuterBridge(private val context: Context) {

    companion object {
        const val TAG        = "PUTER_BRIDGE"
        const val PUTER_CDN  = "https://js.puter.com/v2/"
        const val TIMEOUT_MS = 8000L  // timeout para respuesta Puter
    }

    private var webView: WebView? = null
    private val scope        = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val requestId    = AtomicInteger(0)
    private val callbacks    = ConcurrentHashMap<Int, CompletableDeferred<String>>()

    // Flujo de aprendizaje para retroalimentación
    private val _aprendizaje = MutableSharedFlow<AprendizajeItem>(extraBufferCapacity = 10)
    val aprendizaje: SharedFlow<AprendizajeItem> = _aprendizaje

    var isReady = false
        private set

    // ── JavaScript Interface (JS → Kotlin) ────────────────
    inner class LobitoAndroidBridge {

        @JavascriptInterface
        fun onPuterResponse(id: Int, respuesta: String, error: Boolean) {
            Log.d(TAG, "📨 Respuesta Puter [id=$id]: ${respuesta.take(60)}")
            callbacks[id]?.complete(if (error) "" else respuesta)
            callbacks.remove(id)
        }

        @JavascriptInterface
        fun onPuterContexto(id: Int, jsonContexto: String) {
            callbacks[id]?.complete(jsonContexto)
            callbacks.remove(id)
        }

        @JavascriptInterface
        fun onPuterFusion(id: Int, textoFusion: String) {
            callbacks[id]?.complete(textoFusion)
            callbacks.remove(id)
        }

        @JavascriptInterface
        fun onPuterAprendizaje(id: Int, jsonAprendizaje: String) {
            scope.launch {
                try {
                    val json = org.json.JSONObject(jsonAprendizaje)
                    _aprendizaje.emit(AprendizajeItem(
                        util      = json.optBoolean("util", true),
                        mejora    = json.optString("mejora", ""),
                        categoria = json.optString("categoria", "general")
                    ))
                } catch (e: Exception) { /* JSON inválido, ignorar */ }
            }
            callbacks[id]?.complete(jsonAprendizaje)
            callbacks.remove(id)
        }
    }

    // ── Inicializar WebView oculto ─────────────────────────
    fun inicializar(onReady: () -> Unit) {
        scope.launch(Dispatchers.Main) {
            webView = WebView(context).apply {
                settings.apply {
                    javaScriptEnabled       = true
                    domStorageEnabled       = true
                    databaseEnabled         = true
                    allowContentAccess      = true
                    mixedContentMode        = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                }
                addJavascriptInterface(LobitoAndroidBridge(), "LobitoAndroid")

                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        Log.i(TAG, "✅ Página cargada, inyectando Lobito Cerebro JS...")
                        inyectarCerebroJS()
                    }
                    override fun onReceivedError(
                        view: WebView?, request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        Log.e(TAG, "❌ WebView error: ${error?.description}")
                    }
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(msg: ConsoleMessage?): Boolean {
                        Log.d(TAG, "JS Console: ${msg?.message()}")
                        return true
                    }
                }

                // Página mínima que carga puter.js desde CDN
                loadDataWithBaseURL(
                    "https://js.puter.com",
                    """<!DOCTYPE html>
<html><head>
<script src="$PUTER_CDN"></script>
</head><body>
<script>
// Esperar que puter esté disponible
function waitForPuter(cb, tries) {
    if (typeof puter !== 'undefined' && puter.ai) { cb(); }
    else if (tries > 0) { setTimeout(() => waitForPuter(cb, tries-1), 200); }
    else { LobitoAndroid.onPuterResponse(-1, "puter_timeout", true); }
}
window.onload = () => waitForPuter(() => {
    LobitoAndroid.onPuterResponse(0, "puter_ready", false);
}, 25);
</script></body></html>""",
                    "text/html", "UTF-8", null
                )
            }

            // Esperar señal de que Puter está listo
            waitForPuterReady(onReady)
        }
    }

    private fun waitForPuterReady(onReady: () -> Unit) {
        val deferred = CompletableDeferred<String>()
        callbacks[0] = deferred
        scope.launch {
            try {
                val result = withTimeout(15_000L) { deferred.await() }
                if (result == "puter_ready") {
                    isReady = true
                    Log.i(TAG, "🧠 Puter.js listo")
                    onReady()
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "⚠ Puter.js timeout — modo Gemini solo")
            }
        }
    }

    private fun inyectarCerebroJS() {
        try {
            val js = context.resources.openRawResource(R.raw.lobito_cerebro)
                .bufferedReader().readText()
            webView?.evaluateJavascript(js) { result ->
                Log.d(TAG, "Cerebro JS inyectado: $result")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error inyectando JS: ${e.message}")
        }
    }

    // ── API pública ────────────────────────────────────────

    /** Consulta rápida a Puter.js — retorna en ~500ms */
    suspend fun consultarRapido(input: String, telemetria: String = ""): String {
        if (!isReady) return ""
        val id = requestId.incrementAndGet()
        val deferred = CompletableDeferred<String>()
        callbacks[id] = deferred

        withContext(Dispatchers.Main) {
            val escaped = input.replace("\"", "\\\"").replace("\n", "\\n")
            val telemEsc = telemetria.replace("\"", "\\\"")
            webView?.evaluateJavascript(
                """llamarCerebro("rapido", "$escaped", "$telemEsc", $id)""",
                null
            )
        }
        return try {
            withTimeout(TIMEOUT_MS) { deferred.await() }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "⏱ Timeout Puter respuesta rápida")
            callbacks.remove(id)
            ""
        }
    }

    /** Análisis de contexto UI → JSON */
    suspend fun analizarContextoUI(textoUI: String): String {
        if (!isReady) return "{}"
        val id = requestId.incrementAndGet()
        val deferred = CompletableDeferred<String>()
        callbacks[id] = deferred

        withContext(Dispatchers.Main) {
            val escaped = textoUI.take(800).replace("\"", "\\\"").replace("\n", " ")
            webView?.evaluateJavascript(
                """llamarCerebro("contexto", "$escaped", "", $id)""",
                null
            )
        }
        return try {
            withTimeout(TIMEOUT_MS) { deferred.await() }
        } catch (e: TimeoutCancellationException) { "{}" }
    }

    /** Fusionar respuesta rápida + profunda */
    suspend fun fusionar(rapida: String, profunda: String): String {
        if (!isReady) return profunda
        val id = requestId.incrementAndGet()
        val deferred = CompletableDeferred<String>()
        callbacks[id] = deferred

        withContext(Dispatchers.Main) {
            val r = rapida.replace("\"", "\\\"")
            val p = profunda.replace("\"", "\\\"")
            webView?.evaluateJavascript(
                """llamarCerebro("fusionar", "$r", "$p", $id)""",
                null
            )
        }
        return try {
            withTimeout(TIMEOUT_MS) { deferred.await() }
        } catch (e: TimeoutCancellationException) { profunda }
    }

    /** Retroalimentación de aprendizaje */
    fun aprender(input: String, resultado: String) {
        if (!isReady) return
        val id = requestId.incrementAndGet()
        callbacks[id] = CompletableDeferred()
        scope.launch(Dispatchers.Main) {
            val i = input.replace("\"", "\\\"")
            val r = resultado.take(200).replace("\"", "\\\"")
            webView?.evaluateJavascript(
                """llamarCerebro("aprender", "$i", "$r", $id)""",
                null
            )
        }
    }

    fun destroy() {
        scope.cancel()
        webView?.destroy()
        webView = null
    }
}

data class AprendizajeItem(
    val util     : Boolean,
    val mejora   : String,
    val categoria: String
)
