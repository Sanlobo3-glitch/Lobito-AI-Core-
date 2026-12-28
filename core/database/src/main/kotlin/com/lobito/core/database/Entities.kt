package com.lobito.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.text.SimpleDateFormat
import java.util.*

@Entity(tableName = "chat_messages")
data class ChatMessage(@PrimaryKey(autoGenerate = true) val id: Long = 0, val sessionId: String, val text: String, val isUser: Boolean, val timestamp: Long, val base64Image: String? = null, val role: String = "user", val type: String = "TEXT", val isHidden: Boolean = false, val fileName: String? = null, val fileMimeType: String? = null)

@Entity(tableName = "chat_sessions")
data class ChatSession(
    @PrimaryKey val id: String, 
    val title: String, 
    val lastTimestamp: Long,
    val formattedDate: String = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(lastTimestamp))
)

@Entity(tableName = "lobito_cache")
data class LobitoCacheEntity(
    @PrimaryKey val key: String, 
    val data: String, 
    val hitCount: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "lobito_metrics")
data class LobitoMetricEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val module: String, val action: String, val durationMs: Long,
    val status: String = "OK", val metadata: String? = null,
    val errorType: String? = null, val networkQuality: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_domains")
data class BlockedDomainEntity(@PrimaryKey val domain: String, val lastBlocked: Long, val blockCount: Int = 1)

@Entity(tableName = "resolvr_cases")
data class CaseEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val sessionId: String, val title: String, val diagnosis: String, val recommendation: String, val riskLevel: String, val timestamp: Long = System.currentTimeMillis())

@Entity(tableName = "memory_entries")
data class MemoryEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val key: String, val value: String)

@androidx.room.Fts4
@Entity(tableName = "lobito_facts")
data class LobitoFact(
    val content: String,
    val tags: String = "",
    val source: String = "auto",
    val timestamp: Long = System.currentTimeMillis()
)

@androidx.room.Entity(tableName = "xp_events")
data class XpEventEntity(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val xpAmount: Int,
    val reason: String,        // "case_resolved", "case_critical", "streak_bonus"
    val timestamp: Long = System.currentTimeMillis()
)

@androidx.room.Entity(tableName = "behavior_metrics")
data class BehaviorMetricEntity(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,   // "app", "domain", "hour", "threat"
    val key: String,
    val count: Int = 1,
    val extra: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history_items")
data class HistoryItemEntity(
    @PrimaryKey val url: String,
    val title: String,
    val timestamp: Long,
    val thumbnailPath: String? = null
)

@Entity(tableName = "news_favorites")
data class NewsFavoriteEntity(
    @PrimaryKey val url: String,
    val title: String,
    val source: String,
    val imageUrl: String,
    val publishedAt: String,
    val category: String
)

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sessionCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
