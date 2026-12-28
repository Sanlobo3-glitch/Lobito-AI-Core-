package com.lobito.core.ai

object AutomationAgent {

    private val pendingTasks = mutableListOf<AutoTask>()

    data class AutoTask(
        val id: String,
        val type: TaskType,
        val target: String,
        val scheduledAt: Long = System.currentTimeMillis()
    )

    enum class TaskType {
        CLOSE_OLD_TABS, CLEAR_HISTORY, BLOCK_DOMAIN,
        DOWNLOAD_FILE, ORGANIZE_BOOKMARKS
    }

    fun scheduleTask(type: TaskType, target: String) {
        pendingTasks.add(AutoTask(
            id = "${type.name}_${System.currentTimeMillis()}",
            type = type,
            target = target
        ))
    }

    fun getPendingTasks(): List<AutoTask> = pendingTasks.toList()

    fun clearCompletedTasks() {
        pendingTasks.clear()
    }

    fun suggestCleanup(tabCount: Int): String? {
        return when {
            tabCount > 15 -> "💡 Tienes $tabCount pestañas. ¿Quieres cerrar las más antiguas?"
            else -> null
        }
    }
}
