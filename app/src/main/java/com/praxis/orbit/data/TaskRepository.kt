package com.praxis.orbit.data

interface TaskRepository {
    suspend fun saveTask(task: TaskEntity): Long
    suspend fun getAllTasks(): List<TaskEntity>
    suspend fun getCommittedTasksForDate(dateIso: String): List<TaskEntity>
    suspend fun updateTaskStatus(taskId: Long, status: String)
    suspend fun deleteAllTasks()
}

class RoomTaskRepository(private val dao: TaskDao) : TaskRepository {
    override suspend fun saveTask(task: TaskEntity): Long = dao.insertTask(task)
    override suspend fun getAllTasks(): List<TaskEntity> = dao.getAllTasks()
    override suspend fun getCommittedTasksForDate(dateIso: String): List<TaskEntity> =
        dao.getCommittedTasksForDate(dateIso)

    override suspend fun updateTaskStatus(taskId: Long, status: String) =
        dao.updateStatus(taskId, status)

    override suspend fun deleteAllTasks() = dao.deleteAllTasks()
}
