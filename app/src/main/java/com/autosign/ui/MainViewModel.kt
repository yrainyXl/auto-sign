package com.autosign.ui

import android.app.Application
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.autosign.model.SignTask
import com.autosign.model.TapStep
import com.autosign.model.TaskRunRecord
import com.autosign.model.TaskRepository
import com.autosign.service.RecordOverlayService
import com.autosign.service.TaskRunnerService
import com.autosign.service.TaskScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AppInfo(val label: String, val packageName: String)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = TaskRepository(app)
    private val scheduler = TaskScheduler(app)

    private val _tasks = MutableStateFlow<List<SignTask>>(emptyList())
    val tasks = _tasks.asStateFlow()

    private val _status = MutableStateFlow("加载中…")
    val status = _status.asStateFlow()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps = _apps.asStateFlow()

    private val _records = MutableStateFlow<List<TaskRunRecord>>(emptyList())
    val records = _records.asStateFlow()

    var isRecording by mutableStateOf(false)
        private set

    var recordingTaskId by mutableStateOf<String?>(null)
        private set

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            _tasks.value = repo.loadAll()
            _records.value = repo.loadRecords()
            _status.value = repo.getStatus()
            loadApps()
        }
    }

    private fun loadApps() {
        val pm = getApplication<Application>().packageManager
        val installed = pm.getInstalledApplications(0)
            .filter { it.flags and ApplicationInfo.FLAG_SYSTEM == 0 }
            .map { AppInfo(pm.getApplicationLabel(it).toString(), it.packageName) }
            .sortedBy { it.label }
        _apps.value = installed
    }

    fun save(task: SignTask) {
        viewModelScope.launch {
            _tasks.value = repo.upsert(task)
            if (task.enabled) scheduler.schedule(task) else scheduler.cancel(task.id)
            _status.value = "已保存：${task.name}"
            _records.value = repo.loadRecords()
        }
    }

    fun delete(taskId: String) {
        viewModelScope.launch {
            scheduler.cancel(taskId)
            _tasks.value = repo.delete(taskId)
            _records.value = repo.loadRecords()
            _status.value = "已删除"
        }
    }

    fun runNow(taskId: String) {
        TaskRunnerService.start(getApplication(), taskId)
        _status.value = "已触发执行"
    }

    fun startRecording(draftTask: SignTask) {
        isRecording = true
        recordingTaskId = draftTask.id
        viewModelScope.launch {
            _tasks.value = repo.upsert(draftTask)
        }
        RecordOverlayService.start(getApplication()) { x, y ->
            viewModelScope.launch {
                val task = _tasks.value.find { it.id == draftTask.id } ?: return@launch
                val newStep = TapStep(label = "点击${task.steps.size + 1}", x = x, y = y)
                val updated = task.copy(steps = task.steps + newStep)
                _tasks.value = repo.upsert(updated)
                _status.value = "录入坐标：($x, $y)"
            }
        }
    }

    fun stopRecording() {
        isRecording = false
        recordingTaskId = null
        RecordOverlayService.stop(getApplication())
    }

    fun refreshStatus() {
        refreshAll()
        _status.value = repo.getStatus()
    }
}
