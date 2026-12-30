import os

path = "/data/data/com.termux/files/home/LobitoAIcore/core/network/src/main/kotlin/com/lobito/core/network/LobitoHttpClient.kt"

if os.path.exists(path):
    with open(path, 'r') as f:
        content = f.read()

    # 1. Eliminamos cabeceras que causan ruido en el SDK 2.5 Flash
    # El servidor de Google a veces se traba con el User-Agent personalizado si es muy largo
    content = content.replace('.header("User-Agent", "LobitoAI-Slim-Security-2026")', '.header("User-Agent", "LobitoAI/1.0")')
    
    # 2. Inyectamos la cabecera de control de flujo que estabilizó el 429
    if '"X-Goog-Api-Key"' not in content:
        content = content.replace('.header("Content-Type", "application/json")', 
                                '.header("Content-Type", "application/json")\n                .header("X-Goog-FieldMask", "candidates.content.parts.text")')

    # 3. El cambio clave: Forzar HTTP/1.1 para evitar que el Multiplexing de HTTP/2 dispare el 429
    if '.protocols(listOf(okhttp3.Protocol.HTTP_1_1))' not in content:
        content = content.replace('.build()', '    .protocols(listOf(okhttp3.Protocol.HTTP_1_1))\n        .build()')

    with open(path, 'w') as f:
        f.write(content)
    print("✅ Configuración de red restaurada a la versión estable (HTTP/1.1 + FieldMask).")
else:
    print("❌ Error: No se encontró el archivo.")
