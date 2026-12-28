import os
import re

path = os.path.expanduser("~") + "/LobitoAIcore/feature/web/src/main/kotlin/com/lobito/feature/web/WebViewActivity.kt"

with open(path, 'r') as f:
    content = f.read()

# Buscamos la funcion downloadImage para usarla como punto de corte seguro
match = re.search(r"private fun downloadImage\(url: String\).*?\}", content)

if match:
    corte = match.end()
    # Mantenemos todo intacto hasta que termina la funcion downloadImage
    contenido_limpio = content[:corte]
    
    # Agregamos los metodos exactos, con sus firmas correctas y cerramos la clase
    bloque_final = """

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
        val printManager = getSystemService(android.content.Context.PRINT_SERVICE) as android.print.PrintManager
        val printAdapter = webView.createPrintDocumentAdapter("Lobito_Web_Print")
        printManager.print("Lobito_Print_Job", printAdapter, android.print.PrintAttributes.Builder().build())
    }
}
"""
    # Sobreescribimos el archivo uniendo el codigo limpio y el bloque final
    with open(path, 'w') as f:
        f.write(contenido_limpio + bloque_final)
    print("¡Cirugía exitosa! Estructura de la clase regenerada correctamente.")
else:
    print("Error: No encontré la función downloadImage para hacer el corte.")
