import os

path = "app/src/main/kotlin/com/lobito/core/system/Decision.kt"
if os.path.exists(path):
    with open(path, "r") as f:
        content = f.read()
    
    if "SOVEREIGNTY" not in content:
        # Insertamos SOVEREIGNTY antes de NONE o al final de la lista
        if "NONE" in content:
            content = content.replace("NONE", "SOVEREIGNTY, NONE")
        else:
            content = content.replace("enum class AgentType {", "enum class AgentType {\n    SOVEREIGNTY,")
        
        with open(path, "w") as f:
            f.write(content)
        print("[OK] AgentType.SOVEREIGNTY registrado en Decision.kt")
    else:
        print("[SKIP] SOVEREIGNTY ya estaba presente.")
else:
    print("[ERROR] No se encontró Decision.kt")
