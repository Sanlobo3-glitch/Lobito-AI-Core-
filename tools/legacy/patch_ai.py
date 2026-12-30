import os

path = "/data/data/com.termux/files/home/LobitoAIcore/feature/chat/src/main/kotlin/com/lobito/feature/chat/AiAssistant.kt"

if os.path.exists(path):
    with open(path, 'r') as f:
        content = f.read()

    # 1. Inyectamos un delay preventivo para evitar el "burst" (ráfaga)
    old_start = 'try {'
    new_start = 'try {\n                delay(500) // Richard: Seguro anti-ráfaga para 2.5 Flash'

    # 2. Optimizamos parámetros para el SDK 2.5 Flash
    old_config = 'put("maxOutputTokens", 1024)'
    new_config = 'put("maxOutputTokens", 1024)\n            put("topP", 0.9)\n            put("topK", 40)'

    if new_start not in content:
        content = content.replace(old_start, new_start, 1)

    if new_config not in content:
        content = content.replace(old_config, new_config)

    with open(path, 'w') as f:
        f.write(content)
    print("✅ Parche de estabilidad para Gemini 2.5 Flash aplicado correctamente.")
else:
    print("❌ Error: No se encontró el archivo AiAssistant.kt")
