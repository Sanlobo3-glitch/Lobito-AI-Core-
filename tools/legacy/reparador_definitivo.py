import os

path = os.path.expanduser("~") + "/LobitoAIcore/feature/web/src/main/kotlin/com/lobito/feature/web/WebViewActivity.kt"

# Definimos el bloque de código limpio y correcto
bloque_correcto = """    private fun downloadImage(url: String) { DownloadFacade.start(this, url) }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().build())
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
    }

    fun printCurrentPage() {
        val webView = currentWebView ?: return
        val printManager = getSystemService(Context.PRINT_SERVICE) as android.print.PrintManager
        val printAdapter = webView.createPrintDocumentAdapter("Lobito_Web_Print")
        printManager.print("Lobito_Print_Job", printAdapter, android.print.PrintAttributes.Builder().build())
    }
}
"""

with open(path, 'r') as f:
    content = f.read()

# Buscamos el punto de corte justo antes del error: donde empieza downloadImage
corte = content.find("private fun downloadImage(url: String)")

if corte != -1:
    # Cortamos todo lo anterior y pegamos el bloque correcto
    nuevo_contenido = content[:corte] + bloque_correcto
    with open(path, 'w') as f:
        f.write(nuevo_contenido)
    print("Reparación aplicada con éxito. Estructura de llaves corregida.")
else:
    print("Error: No se encontró el punto de anclaje para la reparación.")
