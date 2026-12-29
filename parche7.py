p="core/database/src/main/kotlin/com/lobito/core/database/LobitoDatabase.kt"
t=open(p).read()
old="""                } catch (e: Exception) {
                    android.util.Log.e("LobitoDatabase", "Error descifrando passphrase: \\${e.message}")
                    generateAndStorePassphrase(prefs, keyAlias)
                }"""
# construir old real sin escapes
old=old.replace("\\\\$","\\$")
new="""                } catch (e: Exception) {
                    // Puede ser passphrase legacy sin cifrar: intentar Base64 directo.
                    // NUNCA generar una nueva aqui: dejaria la BD cifrada ilegible.
                    android.util.Log.e("LobitoDatabase", "Descifrado fallo, probando legacy: ${e.message}")
                    try {
                        android.util.Base64.decode(stored, android.util.Base64.NO_WRAP)
                    } catch (e2: Exception) {
                        throw IllegalStateException("Passphrase de BD irrecuperable", e2)
                    }
                }"""
assert old in t, "bloque no encontrado"
t=t.replace(old,new)
t=t.replace(".fallbackToDestructiveMigration()",".setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)\n                .fallbackToDestructiveMigration()")
open(p,"w").write(t)
print("ok parche7: passphrase segura + WAL")
