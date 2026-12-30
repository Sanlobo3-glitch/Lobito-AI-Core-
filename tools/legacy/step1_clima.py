import os
BASE = "feature/clima/src/main"
KOTLIN = f"{BASE}/kotlin/com/lobito/feature/clima"
RES    = f"{BASE}/res/layout"
for d in [KOTLIN, RES, f"{BASE}"]:
    os.makedirs(d, exist_ok=True)
build_gradle = """\
plugins {
    id 'com.android.library'
    id 'kotlin-android'
}
android {
    namespace 'com.lobito.feature.clima'
    compileSdk 34
    defaultConfig {
        minSdk 24
        targetSdk 34
    }
    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = '17' }
}
dependencies {
    implementation project(':core:network')
    implementation project(':core:utils')
    implementation project(':core:ui')
    implementation 'androidx.core:core-ktx:1.12.0'
    implementation 'androidx.appcompat:appcompat:1.6.1'
    implementation 'androidx.lifecycle:lifecycle-viewmodel-ktx:2.7.0'
    implementation 'androidx.lifecycle:lifecycle-runtime-ktx:2.7.0'
    implementation 'com.squareup.okhttp3:okhttp:4.12.0'
    implementation 'org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3'
}
"""
with open("feature/clima/build.gradle", "w") as f:
    f.write(build_gradle)
manifest = """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
</manifest>"""
with open(f"{BASE}/AndroidManifest.xml", "w") as f:
    f.write(manifest)
print("[OK] Paso 1: Estructura creada.")
