import os
path = os.path.expanduser("~") + "/LobitoAIcore/feature/web/src/main/kotlin/com/lobito/feature/web/WebViewActivity.kt"

with open(path, 'r') as f:
    content = f.read()

# 1. Eliminar duplicados de onUserLeaveHint
pattern = r"override fun onUserLeaveHint\(\).*?\{.*?\}"
import re
matches = list(re.finditer(pattern, content, re.DOTALL))
if len(matches) > 1:
    # Mantenemos solo el primero
    content = content[:matches[0].end()] + content[matches[0].end():].replace("override fun onUserLeaveHint() {", "", 1)
    # Nota: Esto es un ajuste simple, si el archivo es muy complejo, borraremos manualmente la duplicidad
    content = re.sub(r"override fun onUserLeaveHint\(\).*?\{.*?\}", "override fun onUserLeaveHint() {\n        super.onUserLeaveHint()\n        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {\n            enterPictureInPictureMode(android.app.PictureInPictureParams.Builder().build())\n        }\n    }", content, count=1, flags=re.DOTALL)

# 2. Corregir firma de onPictureInPictureModeChanged
bad_sig = "override fun onPictureInPictureModeChanged(isInPip: Boolean, newConfig: android.content.res.Configuration?)"
good_sig = "override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration)"
content = content.replace(bad_sig, good_sig)

with open(path, 'w') as f:
    f.write(content)

print("Parche aplicado con éxito.")
