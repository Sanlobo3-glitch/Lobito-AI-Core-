package com.lobito.feature.web

import java.util.UUID

data class TabState(
    val id: String = UUID.randomUUID().toString(),
    var url: String,
    var title: String = "Nueva Pestaña",
    val isIncognito: Boolean,
    var faviconByteArray: ByteArray? = null,
    var screenshotByteArray: ByteArray? = null,
    var lastAccessed: Long = System.currentTimeMillis(),
    var groupTag: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as TabState

        if (id != other.id) return false
        if (url != other.url) return false
        if (title != other.title) return false
        if (isIncognito != other.isIncognito) return false
        if (lastAccessed != other.lastAccessed) return false
        if (groupTag != other.groupTag) return false
        if (faviconByteArray != null) {
            if (other.faviconByteArray == null) return false
            if (!faviconByteArray.contentEquals(other.faviconByteArray)) return false
        } else if (other.faviconByteArray != null) return false
        if (screenshotByteArray != null) {
            if (other.screenshotByteArray == null) return false
            if (!screenshotByteArray.contentEquals(other.screenshotByteArray)) return false
        } else if (other.screenshotByteArray != null) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + url.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + isIncognito.hashCode()
        result = 31 * result + lastAccessed.hashCode()
        result = 31 * result + (groupTag?.hashCode() ?: 0)
        result = 31 * result + (faviconByteArray?.contentHashCode() ?: 0)
        result = 31 * result + (screenshotByteArray?.contentHashCode() ?: 0)
        return result
    }
}
