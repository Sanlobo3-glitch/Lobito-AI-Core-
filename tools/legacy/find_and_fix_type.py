import os

# Rutas probables según tu estructura modular
rutas = [
    "app/src/main/kotlin/com/lobito/core/system/AgentType.kt",
    "core/src/main/kotlin/com/lobito/core/system/AgentType.kt"
]

found = False
for path in rutas:
    if os.path.exists(path):
        with open(path, "r") as f:
            content = f.read()
        if "SOVEREIGNTY" not in content:
            # Buscamos LEARNING para insertar después, o al final del enum
            if "LEARNING" in content:
                content = content.replace("LEARNING", "LEARNING, SOVEREIGNTY")
            else:
                content = content.replace("enum class AgentType {", "enum class AgentType {\n    SOVEREIGNTY,")
            
            with open(path, "w") as f:
                f.write(content)
            print(f"[OK] AgentType actualizado en: {path}")
        else:
            print(f"[SKIP] SOVEREIGNTY ya existe en {path}")
        found = True
        break

if not found:
    print("[ERROR] No se encontró AgentType.kt. Por favor, ejecuta 'find . -name AgentType.kt'")
