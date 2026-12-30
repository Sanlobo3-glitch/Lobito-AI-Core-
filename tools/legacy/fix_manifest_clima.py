import os

# Buscamos el Manifest del módulo APP
PATH = "app/src/main/AndroidManifest.xml"

if os.path.exists(PATH):
    with open(PATH, "r") as f:
        content = f.read()

    # La declaración de la actividad
    clima_entry = '\n        <activity android:name="com.lobito.feature.clima.ClimaActivity" android:exported="false" />'

    # Verificamos si ya existe para no duplicar
    if "com.lobito.feature.clima.ClimaActivity" not in content:
        # Insertamos antes del cierre de la etiqueta </application>
        if "</application>" in content:
            new_content = content.replace("</application>", clima_entry + "\n    </application>")
            with open(PATH, "w") as f:
                f.write(new_content)
            print("[OK] ClimaActivity declarada en el Manifest.")
        else:
            print("[ERR] No se encontró la etiqueta </application>")
    else:
        print("[SKIP] La actividad ya estaba declarada.")
else:
    print("[ERR] No se encontró el AndroidManifest.xml en app/")
