import os

path = "app/src/main/kotlin/com/lobito/agents/AgentManager.kt"
with open(path, "r") as f:
    lines = f.readlines()

new_content = []
for line in lines:
    new_content.append(line)
    # Inyectar instancia
    if "val learning   = LearningAgent(context)" in line:
        new_content.append("    val sovereignty = SovereigntyAgent(context)\n")
    # Inyectar lógica de ejecución
    if "AgentType.LEARNING   -> learning.handle(decision)" in line:
        new_content.append("            AgentType.SOVEREIGNTY -> sovereignty.handle(decision)\n")

with open(path, "w") as f:
    f.writelines(new_content)
print("[OK] AgentManager vinculado con SovereigntyAgent.")
