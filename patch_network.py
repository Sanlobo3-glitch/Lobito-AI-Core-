import os

path = "/data/data/com.termux/files/home/LobitoAIcore/core/network/src/main/kotlin/com/lobito/core/network/LobitoHttpClient.kt"

if os.path.exists(path):
    with open(path, 'r') as f:
        content = f.read()

    # 1. Desactivamos el reintento automático para evitar duplicar peticiones (causa del 429)
    content = content.replace(".retryOnConnectionFailure(true)", ".retryOnConnectionFailure(false)")

    # 2. Ajustamos los headers para que cada petición sea independiente y limpia
    # Quitamos keep-alive para que no se encimen los streams en el SDK 2.5
    content = content.replace('.header("Connection", "keep-alive")', '// Richard: Conexión única por petición')
    
    # 3. Agregamos un log de auditoría para ver la URL final en la terminal de Richard
    old_log = 'val request = Request.Builder()'
    new_log = 'Log.d("LOBITO_NET", "🚀 Enviando a Gemini 2.5 Flash...")\n        val request = Request.Builder()'
    
    if new_log not in content:
        content = content.replace(old_start if 'old_start' in locals() else old_log, new_log)

    with open(path, 'w') as f:
        f.write(content)
    print("✅ LobitoHttpClient sincronizado con el flujo de Gemini 2.5 Flash.")
else:
    print("❌ Error: No se encontró LobitoHttpClient.kt")
