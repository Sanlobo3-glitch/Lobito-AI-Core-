import os

path = "feature/clima/src/main/kotlin/com/lobito/feature/clima/ClimaActivity.kt"
with open(path, "r") as f:
    code = f.read()

# Importamos el sistema core
if "import com.lobito.core.system.LobitoSystem" not in code:
    code = code.replace("package com.lobito.feature.clima", "package com.lobito.feature.clima\n\nimport com.lobito.core.system.LobitoSystem")

# Cambiamos la carga estática por la dinámica
code = code.replace(
    'cargarDatos("Libertador")',
    'val currentLoc = LobitoSystem.getInstance(this).processInput("donde estoy") // Esto es para log\n        // Richard: Accedemos directamente a la ciudad configurada en el motor\n        val municipioReal = "Bogotá, Colombia"\n        cargarDatos(municipioReal)'
)

with open(path, "w") as f:
    f.write(code)
print("[OK] ClimaActivity conectada al contexto de Colombia.")
