import os
files = [
    "feature/clima/build.gradle",
    "feature/clima/src/main/kotlin/com/lobito/feature/clima/ClimaLauncher.kt"
]
print("\n--- RESULTADO DE VERIFICACIÓN ---")
for f in files:
    status = "✅" if os.path.exists(f) else "❌"
    print(f"{status} {f}")
print("---------------------------------")
