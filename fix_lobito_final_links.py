path = "core/ai/src/main/kotlin/com/lobito/core/system/LobitoSystem.kt"
with open(path, "r") as f:
    content = f.read()

# Corregimos los imports para que coincidan con la nueva estructura del Core
content = content.replace("import com.lobito.core.cognitive.DecisionEngine", "import com.lobito.core.ai.DecisionEngine")
# El resto (agents y memory) mantienen su package, así que si están en el mismo módulo o dependencias, funcionarán.

with open(path, "w") as f:
    f.write(content)
