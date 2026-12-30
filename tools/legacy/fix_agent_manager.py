import os

PATH = "app/src/main/kotlin/com/lobito/agents/AgentManager.kt"

with open(PATH, "r") as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    new_lines.append(line)
    # Inyectamos la instancia del agente
    if "val learning   = LearningAgent(context)" in line:
        new_lines.append("    val sovereignty = SovereigntyAgent(context)\n")
    
    # Inyectamos el manejo de la decisión
    if "AgentType.LEARNING   -> learning.handle(decision)" in line:
        new_lines.append("            AgentType.SOVEREIGNTY -> sovereignty.handle(decision)\n")

with open(PATH, "w") as f:
    f.writelines(new_lines)

print("[OK] SovereigntyAgent integrado en AgentManager")
