package com.lobito.core.database

import android.content.Context
import androidx.room.*
import com.lobito.core.utils.CryptoManager
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory

@Database(
    entities = [
        ChatMessage::class,
        MemoryEntry::class,
        ChatSession::class,
        LobitoCacheEntity::class,
        LobitoMetricEntity::class,
        BlockedDomainEntity::class,
        CaseEntity::class,
        LobitoFact::class,
        XpEventEntity::class,
        BehaviorMetricEntity::class,
        HistoryItemEntity::class,
        NewsFavoriteEntity::class,
        ProjectEntity::class,
        UserMemoryEntity::class,
        KnowledgeEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class LobitoDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun behaviorMetricDao(): BehaviorMetricDao
    abstract fun memoryDao(): MemoryDao
    abstract fun sessionDao(): SessionDao
    abstract fun lobitoCacheDao(): LobitoCacheDao
    abstract fun metricDao(): LobitoMetricDao
    abstract fun blockedDomainDao(): BlockedDomainDao
    abstract fun caseDao(): CaseDao
    abstract fun xpDao(): XpDao
    abstract fun factDao(): LobitoFactDao
    abstract fun historyItemDao(): HistoryItemDao
    abstract fun newsFavoriteDao(): NewsFavoriteDao
    abstract fun projectDao(): ProjectDao
    abstract fun userMemoryDao(): UserMemoryDao
    abstract fun knowledgeDao(): KnowledgeDao

    companion object {
        @Volatile private var INSTANCE: LobitoDatabase? = null

        // Passphrase cifrada con Android Keystore via CryptoManager
        private fun getPassphrase(context: Context): ByteArray {
            val keyAlias = "LobitoDBKey_v2"
            val prefs    = context.getSharedPreferences("lobito_db_prefs", Context.MODE_PRIVATE)
            val stored   = prefs.getString(keyAlias, null)
            if (stored != null) {
                // Descifrar passphrase existente con Keystore
                return try {
                    val plain = CryptoManager.decrypt(stored)
                    android.util.Base64.decode(plain, android.util.Base64.NO_WRAP)
                } catch (e: Exception) {
                    // Puede ser passphrase legacy sin cifrar: intentar Base64 directo.
                    // NUNCA generar una nueva aqui: dejaria la BD cifrada ilegible.
                    android.util.Log.e("LobitoDatabase", "Descifrado fallo, probando legacy: ${e.message}")
                    try {
                        android.util.Base64.decode(stored, android.util.Base64.NO_WRAP)
                    } catch (e2: Exception) {
                        throw IllegalStateException("Passphrase de BD irrecuperable", e2)
                    }
                }
            }
            return generateAndStorePassphrase(prefs, keyAlias)
        }

        private fun generateAndStorePassphrase(
            prefs:    android.content.SharedPreferences,
            keyAlias: String
        ): ByteArray {
            val bytes   = ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }
            val encoded = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            // Cifrar con Android Keystore antes de guardar
            val encrypted = CryptoManager.encryptOrNull(encoded) ?: encoded
            prefs.edit().putString(keyAlias, encrypted).apply()
            android.util.Log.i("LobitoDatabase", "✅ Passphrase generada y cifrada con Keystore")
            return bytes
        }

        fun getDatabase(context: Context): LobitoDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }

        private fun buildDatabase(context: Context): LobitoDatabase {
            SQLiteDatabase.loadLibs(context)
            val passphrase = getPassphrase(context)
            val factory = SupportFactory(passphrase)
            return Room.databaseBuilder(
                context.applicationContext,
                LobitoDatabase::class.java,
                "lobito_db"
            )
                .openHelperFactory(factory)
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
