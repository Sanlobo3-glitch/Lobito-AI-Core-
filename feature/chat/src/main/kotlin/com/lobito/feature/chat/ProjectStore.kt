package com.lobito.feature.chat

import android.content.Context
import com.lobito.core.database.LobitoDatabase
import com.lobito.core.database.ProjectEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

object ProjectStore {

    private fun dao(ctx: Context) = LobitoDatabase.getDatabase(ctx).projectDao()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    data class Project(
        val id: String,
        val name: String,
        val sessionCount: Int = 0,
        val createdAt: Long = System.currentTimeMillis()
    )

    fun getAll(ctx: Context): List<Project> = runBlocking(Dispatchers.IO) {
        dao(ctx).getAll().map { it.toProject() }
    }

    fun save(ctx: Context, name: String): Project? {
        val all = getAll(ctx)
        if (all.size >= 10) return null
        if (all.any { it.name.equals(name, ignoreCase = true) }) return null
        val project = Project(id = System.currentTimeMillis().toString(), name = name.trim())
        scope.launch { dao(ctx).insert(project.toEntity()) }
        return project
    }

    fun delete(ctx: Context, id: String) {
        scope.launch { dao(ctx).deleteById(id) }
    }

    fun incrementCount(ctx: Context, id: String) {
        scope.launch {
            val all = dao(ctx).getAll()
            all.find { it.id == id }?.let {
                dao(ctx).update(it.copy(sessionCount = it.sessionCount + 1))
            }
        }
    }

    private fun ProjectEntity.toProject() = Project(id, name, sessionCount, createdAt)
    private fun Project.toEntity()        = ProjectEntity(id, name, sessionCount, createdAt)
}
