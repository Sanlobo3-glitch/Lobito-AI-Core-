import os
PATH = "core/system/src/main/kotlin/com/lobito/core/system/AgentType.kt"

if os.path.exists(PATH):
    with open(PATH, "r") as f:
        content = f.read()
    if "SOVEREIGNTY" not in content:
        content = content.replace("LEARNING,", "LEARNING, SOVEREIGNTY,")
        with open(PATH, "w") as f:
            f.write(content)
        print("[OK] AgentType actualizado.")
else:
    print("[ERROR] No se encontró AgentType.kt")
