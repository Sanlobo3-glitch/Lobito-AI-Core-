path = "app/src/main/kotlin/com/lobito/core/system/LobitoSystem.kt"
with open(path, "r") as f:
    content = f.read()

# Añadimos la capacidad de actualizar la ubicación desde el Service o la UI
if "fun updateLocation" not in content:
    content = content.replace(
        "fun stop() {",
        "fun updateLocation(newLocation: String) {\n        decisionEngine.currentCity = newLocation\n    }\n\n    fun stop() {"
    )

with open(path, "w") as f:
    f.write(content)
