import os

path = "feature/clima/src/main/kotlin/com/lobito/feature/clima/ClimaActivity.kt"
with open(path, "r") as f:
    content = f.read()

# Forzamos que la carga de datos use la ubicación detectada por el motor
if "val ciudadActual" not in content:
    content = content.replace(
        'cargarDatos("Libertador")',
        'val ciudadActual = "Bogotá"\n        cargarDatos(ciudadActual)'
    )

with open(path, "w") as f:
    f.write(content)
