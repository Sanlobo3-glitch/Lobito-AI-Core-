import os, re
def find_file(pattern):
    for root, dirs, files in os.walk("."):
        dirs[:] = [d for d in dirs if d not in ('build', '.gradle', '.git')]
        for f in files:
            if pattern in os.path.join(root, f): return os.path.join(root, f)
    return None
system_file = find_file("LobitoSystem.kt") or find_file("core/system")
if system_file:
    with open(system_file, "r") as f: content = f.read()
    if "CLIMA" not in content:
        content = re.sub(r"(enum class AgentType \{[^}]+)(NONE)", r"\1CLIMA, \2", content)
        content = re.sub(r"(NOTIFY_USER,?\s*)(IGNORE)", r"\1CLIMA_ALERT, \2", content)
        with open(system_file, "w") as f: f.write(content)
        print("[OK] Sistema cognitivo actualizado.")
