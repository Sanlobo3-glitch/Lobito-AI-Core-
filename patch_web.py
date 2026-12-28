import os

path = os.path.expanduser("~") + "/LobitoAIcore/feature/web/src/main/kotlin/com/lobito/feature/web/WebViewActivity.kt"

code_to_insert = """
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().build())
        }
    }

    override fun onPictureInPictureModeChanged(isInPip: Boolean, newConfig: android.content.res.Configuration?) {
        super.onPictureInPictureModeChanged(isInPip, newConfig)
    }

    fun printCurrentPage() {
        val webView = currentWebView ?: return
        val printManager = getSystemService(Context.PRINT_SERVICE) as android.print.PrintManager
        val printAdapter = webView.createPrintDocumentAdapter("Lobito_Web_Print")
        printManager.print("Lobito_Print_Job", printAdapter, android.print.PrintAttributes.Builder().build())
    }
"""

with open(path, 'r') as f:
    content = f.read()

if "}" in content:
    last_brace_index = content.rfind("}")
    new_content = content[:last_brace_index] + code_to_insert + content[last_brace_index:]
    with open(path, 'w') as f:
        f.write(new_content)
    print("Inyección exitosa")
else:
    print("Error: No se encontró la llave.")
