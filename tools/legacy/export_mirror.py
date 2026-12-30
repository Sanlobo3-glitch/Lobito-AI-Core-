#!/usr/bin/env python3
"""
Genera assets/project_mirror.txt con todo el código fuente del proyecto.
Ejecutar desde la raíz de LobitoAIcore antes de compilar.
"""
import os

ROOT = "/data/data/com.termux/files/home/LobitoAIcore"
OUTPUT = f"{ROOT}/app/src/main/assets/project_mirror.txt"

MODULES = [
    "app/src/main/kotlin",
    "core/ai/src/main/kotlin",
    "core/database/src/main/kotlin",
    "core/network/src/main/kotlin",
    "core/ui/src/main/kotlin",
    "core/utils/src/main/kotlin",
    "feature/chat/src/main/kotlin",
    "feature/web/src/main/kotlin",
]

EXTENSIONS = (".kt", ".xml", ".gradle")
MAX_FILE_SIZE = 150_000  # 50KB max por archivo
MAX_TOTAL = 2_000_000     # 800KB total

lines = []
lines.append("🐺 LOBITO PROJECT MIRROR — CÓDIGO FUENTE COMPLETO")
lines.append(f"Generado desde: {ROOT}")
lines.append("=" * 60)

total_chars = 0
file_count = 0

for module in MODULES:
    module_path = os.path.join(ROOT, module)
    if not os.path.exists(module_path):
        continue
    for dirpath, _, filenames in os.walk(module_path):
        for fname in sorted(filenames):
            if not any(fname.endswith(ext) for ext in EXTENSIONS):
                continue
            fpath = os.path.join(dirpath, fname)
            rel = fpath.replace(ROOT + "/", "")
            try:
                with open(fpath, 'r', encoding='utf-8') as f:
                    content = f.read()
                if len(content) > MAX_FILE_SIZE:
                    content = content[:MAX_FILE_SIZE] + "\n... [TRUNCADO]"
                if total_chars + len(content) > MAX_TOTAL:
                    lines.append(f"\n⚠️ LÍMITE DE TAMAÑO ALCANZADO — {file_count} archivos indexados")
                    break
                lines.append(f"\n{'='*60}")
                lines.append(f"📄 {rel}")
                lines.append('='*60)
                lines.append(content)
                total_chars += len(content)
                file_count += 1
            except Exception as e:
                lines.append(f"⚠️ Error leyendo {rel}: {e}")

lines.append(f"\n{'='*60}")
lines.append(f"✅ TOTAL: {file_count} archivos | {total_chars:,} caracteres")

mirror = "\n".join(lines)
with open(OUTPUT, 'w', encoding='utf-8') as f:
    f.write(mirror)

print(f"✅ Mirror generado: {file_count} archivos, {total_chars:,} chars")
print(f"📄 Guardado en: {OUTPUT}")
