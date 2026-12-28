package com.lobito.feature.web

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "blocked_domains")
data class BlockedDomainEntity(
    @PrimaryKey val domain: String,
    val firstBlocked: Long = System.currentTimeMillis(),
    val lastBlocked: Long = System.currentTimeMillis(),
    val blockCount: Int = 1,
    val isWhitelisted: Boolean = false
)
