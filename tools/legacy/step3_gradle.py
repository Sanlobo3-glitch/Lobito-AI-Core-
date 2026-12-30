import os
def update_file(path, search, replace):
    if os.path.exists(path):
        with open(path, "r") as f: c = f.read()
        if replace not in c:
            with open(path, "w") as f: f.write(c.replace(search, f"{search}\n    {replace}"))
            return True
    return False
update_file("settings.gradle", "include ':app'", "include ':feature:clima'")
update_file("app/build.gradle", "implementation project(':feature:chat')", "implementation project(':feature:clima')")
print("[OK] Gradle configurado.")
