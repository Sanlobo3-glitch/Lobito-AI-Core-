import os

PATH = "app/src/main/kotlin/com/lobito/app/MainActivity.kt"

if os.path.exists(PATH):
    with open(PATH, "r") as f:
        content = f.read()

    # 1. Añadir Import
    if "import com.lobito.feature.clima.ClimaLauncher" not in content:
        content = content.replace("package com.lobito.app", "package com.lobito.app\nimport com.lobito.feature.clima.ClimaLauncher")

    # 2. Inyectar Listener en setupNavigation()
    logic = "findViewById<View>(R.id.btn_clima_island).setOnClickListener { ClimaLauncher.abrirDashboard(this) }\n        "
    
    if "btn_clima_island" not in content:
        # Usamos btn_nav como ancla dentro de setupNavigation
        anchor = "findViewById<View>(R.id.btn_nav).setOnClickListener"
        if anchor in content:
            content = content.replace(anchor, logic + anchor)
            with open(PATH, "w") as f:
                f.write(content)
            print("[OK] Lógica vinculada en MainActivity.kt")
        else:
            print("[ERR] No se encontró el ancla en setupNavigation")
    else:
        print("[SKIP] La lógica ya está en el archivo.")
