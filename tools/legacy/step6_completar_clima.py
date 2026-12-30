import os

KOTLIN_DIR = "feature/clima/src/main/kotlin/com/lobito/feature/clima"
RES_DIR = "feature/clima/src/main/res/layout"
os.makedirs(KOTLIN_DIR, exist_ok=True)
os.makedirs(RES_DIR, exist_ok=True)

# 1. ClimaActivity.kt
activity_code = """package com.lobito.feature.clima
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.lobito.feature.clima.ClimaLauncher

class ClimaActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Por ahora un layout simple para validar compilación
        setContentView(R.layout.activity_clima)
    }
}
"""

# 2. activity_clima.xml
layout_code = """<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:gravity="center"
    android:background="#121212">
    <TextView
        android:id="@+id/tv_titulo_clima"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="🌦️ Lobito Clima IA"
        android:textColor="#FFFFFF"
        android:textSize="24sp" />
</LinearLayout>
"""

with open(f"{KOTLIN_DIR}/ClimaActivity.kt", "w") as f: f.write(activity_code)
with open(f"{RES_DIR}/activity_clima.xml", "w") as f: f.write(layout_code)

print("[OK] ClimaActivity y Layout creados. El Unresolved Reference debería desaparecer.")
