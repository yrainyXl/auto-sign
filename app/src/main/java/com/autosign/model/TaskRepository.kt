package com.autosign.model

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class TaskRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("tasks", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }

    suspend fun loadAll(): List<SignTask> = withContext(Dispatchers.IO) {
        val raw = prefs.getString("list", null) ?: return@withContext emptyList()
        runCatching { json.decodeFromString<List<SignTask>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun save(tasks: List<SignTask>) = withContext(Dispatchers.IO) {
        prefs.edit().putString("list", json.encodeToString(tasks)).apply()
    }

    suspend fun loadRecords(): List<TaskRunRecord> = withContext(Dispatchers.IO) {
        val raw = prefs.getString("records", null) ?: return@withContext emptyList()
        runCatching { json.decodeFromString<List<TaskRunRecord>>(raw) }.getOrDefault(emptyList())
    }

    private suspend fun saveRecords(records: List<TaskRunRecord>) = withContext(Dispatchers.IO) {
        prefs.edit().putString("records", json.encodeToString(records.take(200))).apply()
    }

    suspend fun upsert(task: SignTask): List<SignTask> {
        val list = loadAll().toMutableList()
        val idx = list.indexOfFirst { it.id == task.id }
        if (idx >= 0) list[idx] = task else list.add(task)
        save(list)
        return list
    }

    suspend fun delete(taskId: String): List<SignTask> {
        val list = loadAll().filter { it.id != taskId }
        save(list)
        saveRecords(loadRecords().filter { it.taskId != taskId })
        return list
    }

    suspend fun addRunRecord(record: TaskRunRecord): List<TaskRunRecord> {
        val records = listOf(record) + loadRecords().filterNot { it.id == record.id }
        saveRecords(records)
        return records
    }

    suspend fun updateRunRecord(record: TaskRunRecord): List<TaskRunRecord> {
        val records = loadRecords().map { existing ->
            if (existing.id == record.id) record else existing
        }
        saveRecords(records)
        return records
    }

    fun getStatus(): String = prefs.getString("status", "就绪") ?: "就绪"
    fun setStatus(s: String) = prefs.edit().putString("status", s).apply()
}
