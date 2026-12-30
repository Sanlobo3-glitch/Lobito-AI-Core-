path = "feature/clima/src/main/kotlin/com/lobito/feature/clima/ClimaActivity.kt"
with open(path, "r") as f:
    lines = f.readlines()

new_lines = []
for line in lines:
    # Corregimos el import que falló
    if "import com.lobito.core.system.LobitoSystem" in line or "import com.lobito.core.system" in line:
        new_lines.append("import com.lobito.core.system.LobitoSystem\n")
    else:
        new_lines.append(line)

with open(path, "w") as f:
    f.writelines(new_lines)
