import os

path = os.path.expanduser("~") + "/LobitoAIcore/feature/web/src/main/kotlin/com/lobito/feature/web/WebViewActivity.kt"

with open(path, 'r') as f:
    lines = f.readlines()

# Vamos a reconstruir el archivo manteniendo lo sano y quitando lo duplicado
# Lineas 1128 a 1197 son las que tienen los problemas (duplicados y el error de sintaxis en 1133)
# Vamos a quedarnos con todo hasta la linea 1127 (la llave de onBackPressed)
# Y luego insertaremos el bloque correcto una sola vez.

bloque_correcto = """
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().build())
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        bottomContainer.visibility = if (isInPictureInPictureMode) View.GONE else View.VISIBLE
    }

    fun printCurrentPage() {
        val webView = currentWebView ?: return
        val printManager = getSystemService(android.content.Context.PRINT_SERVICE) as android.print.PrintManager
        val printAdapter = webView.createPrintDocumentAdapter("Lobito_Web_Print")
        printManager.print("Lobito_Print_Job", printAdapter, android.print.PrintAttributes.Builder().build())
    }
"""

# Escribir el archivo final: líneas 0 a 1126 + bloque correcto + llave final
with open(path, 'w') as f:
    f.writelines(lines[:1127])
    f.write(bloque_correcto)
    f.write("\n}") # Llave final de la clase

print("Archivo limpiado y reconstruido con éxito.")
