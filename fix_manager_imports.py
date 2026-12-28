path = "app/src/main/kotlin/com/lobito/agents/AgentManager.kt"
with open(path, "r") as f:
    lines = f.readlines()

# Filtramos líneas que puedan estar duplicadas o mal importadas
unique_lines = []
for line in lines:
    if line not in unique_lines:
        unique_lines.append(line)

with open(path, "w") as f:
    f.writelines(unique_lines)
print("[OK] AgentManager.kt saneado.")
