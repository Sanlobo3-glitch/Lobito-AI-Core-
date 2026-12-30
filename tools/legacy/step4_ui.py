import os
K_DIR = "feature/clima/src/main/kotlin/com/lobito/feature/clima"
launcher = """package com.lobito.feature.clima
import android.content.Context
import android.content.Intent
object ClimaLauncher {
    fun abrirDashboard(context: Context) {
        val intent = Intent(context, ClimaActivity::class.java)
        context.startActivity(intent)
    }
}"""
with open(f"{K_DIR}/ClimaLauncher.kt", "w") as f: f.write(launcher)
print("[OK] Launcher creado.")
