#!/bin/bash
set -e

echo "🐺 LobitoAI Build Pipeline"
echo "━━━━━━━━━━━━━━━━━━━━━━━━━"

TEST_LOG="$HOME/test_out.txt"

# ── Paso 1: Mirror ─────────────────────────────────────
echo ""
echo "📦 Paso 1/3 — Actualizando mirror..."
python3 export_mirror.py
echo "✅ Mirror actualizado"

# ── Paso 2: Tests Debug ────────────────────────────────
echo ""
echo "🧪 Paso 2/3 — Ejecutando tests..."
./gradlew testDebugUnitTest 2>&1 | tee "$TEST_LOG" | grep -E "FAILED|BUILD" | tail -5
TEST_EXIT=${PIPESTATUS[0]}

# Leer resultados desde XML — compatible con Termux
SUMMARY=$(python3 - << 'PYEOF2'
import glob, xml.etree.ElementTree as ET
xmls = glob.glob("**/test-results/**/*.xml", recursive=True)
total, failed = 0, 0
for xml in xmls:
    try:
        root = ET.parse(xml).getroot()
        total += int(root.attrib.get("tests", 0))
        failed += int(root.attrib.get("failures", 0)) + int(root.attrib.get("errors", 0))
    except: pass
print(f"{total} tests, {failed} failed")
PYEOF2
)

if [ $TEST_EXIT -ne 0 ]; then
    echo "❌ $SUMMARY"
    grep "FAILED" "$TEST_LOG" | head -10
    echo "🚫 Build abortado"
    exit 1
else
    echo "✅ $SUMMARY"
fi

# ── Paso 3: Compilación Debug ──────────────────────────
echo ""
echo "🔨 Paso 3/3 — Compilando APK Debug..."
./gradlew assembleDebug 2>&1 | tail -5

echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "🐺 BUILD EXITOSO"
APK_PATH=$(find . -name "*.apk" -path "*/debug/*" | head -1)
if [ -n "$APK_PATH" ]; then
    APK_SIZE=$(du -h "$APK_PATH" | cut -f1)
    echo "📱 APK: $APK_PATH ($APK_SIZE)"
fi
echo "━━━━━━━━━━━━━━━━━━━━━━━━━"
