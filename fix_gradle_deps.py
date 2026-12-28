path = "feature/clima/build.gradle"
if not os.path.exists(path):
    path = "feature/clima/build.gradle.kts" # Por si usas Kotlin DSL

with open(path, "r") as f:
    content = f.read()

if 'implementation project(":app")' not in content and 'implementation project(":core")' not in content:
    # Añadimos la dependencia al bloque de dependencies
    content = content.replace("dependencies {", 'dependencies {\n    implementation project(":app")')

with open(path, "w") as f:
    f.write(content)
