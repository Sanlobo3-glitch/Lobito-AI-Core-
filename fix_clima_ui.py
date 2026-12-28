import os

# 1. Reconstruir el XML con los IDs exactos
XML_DIR = "feature/clima/src/main/res/layout"
if not os.path.exists(XML_DIR):
    os.makedirs(XML_DIR)

xml_content = """<?xml version="1.0" encoding="utf-8"?>
<RelativeLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="#0A0A0A"
    android:padding="24dp">

    <TextView
        android:id="@+id/tv_city"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="SICP - Conectando..."
        android:textColor="#88FFFFFF"
        android:textSize="18sp"
        android:layout_centerHorizontal="true"
        android:layout_marginTop="40dp"/>

    <TextView
        android:id="@+id/tv_temp"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="--°C"
        android:textColor="#FFFFFF"
        android:textSize="90sp"
        android:fontFamily="sans-serif-thin"
        android:layout_centerInParent="true"/>

    <TextView
        android:id="@+id/tv_desc"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_below="@id/tv_temp"
        android:layout_centerHorizontal="true"
        android:text="Analizando Motor ML..."
        android:textColor="#CCFFFFFF"
        android:textSize="20sp" />

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_alignParentBottom="true"
        android:layout_marginBottom="50dp"
        android:orientation="horizontal"
        android:weightSum="1">

        <LinearLayout
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:gravity="center"
            android:orientation="vertical">
            <TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="Humedad" android:textColor="#66FFFFFF" android:textSize="12sp"/>
            <TextView android:id="@+id/tv_hum" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="--%" android:textColor="#FFF" android:textSize="16sp" android:textStyle="bold"/>
        </LinearLayout>

    </LinearLayout>
</RelativeLayout>
"""

with open(f"{XML_DIR}/activity_clima.xml", "w") as f:
    f.write(xml_content)
print("[OK] Layout activity_clima.xml reconstruido con IDs correctos.")

# 2. Asegurar el import de R en ClimaActivity.kt
K_FILE = "feature/clima/src/main/kotlin/com/lobito/feature/clima/ClimaActivity.kt"
if os.path.exists(K_FILE):
    with open(K_FILE, "r") as f:
        content = f.read()
    
    if "import com.lobito.feature.clima.R" not in content:
        content = content.replace("import android.os.Bundle", "import android.os.Bundle\nimport com.lobito.feature.clima.R")
        with open(K_FILE, "w") as f:
            f.write(content)
        print("[OK] Import de R inyectado en ClimaActivity.")
