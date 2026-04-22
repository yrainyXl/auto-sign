package com.autosign.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Path
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.autosign.model.SignTask
import com.autosign.model.TapStep
import com.autosign.model.TaskRunRecord
import com.autosign.model.TaskRunStatus
import com.autosign.model.TaskRepository
import com.autosign.model.WaitStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

class SignAccessibilityService : AccessibilityService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val repo by lazy { TaskRepository(applicationContext) }
    private val mutex = Mutex()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceInfo = serviceInfo.apply {
            eventTypes = AccessibilityEvent.TYPES_ALL_MASK
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = flags or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
            notificationTimeout = 100
        }
        Log.i(TAG, "无障碍服务已连接")
        repo.setStatus("无障碍服务已连接")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun execute(taskId: String, recordId: String? = null, onDone: (() -> Unit)? = null) {
        scope.launch {
            mutex.withLock {
                try {
                    runTask(taskId, recordId)
                } catch (e: Exception) {
                    Log.e(TAG, "任务异常", e)
                    repo.setStatus("异常：${e.message}")
                    updateRunRecord(recordId, TaskRunStatus.Failed, e.message ?: "任务异常")
                } finally {
                    onDone?.invoke()
                }
            }
        }
    }

    private suspend fun runTask(taskId: String, recordId: String?) {
        val tasks = repo.loadAll()
        val task = tasks.find { it.id == taskId }
        if (task == null) {
            Log.w(TAG, "任务不存在: $taskId")
            repo.setStatus("任务不存在")
            updateRunRecord(recordId, TaskRunStatus.Failed, "任务不存在")
            return
        }
        Log.i(TAG, "开始执行: ${task.name}, ${task.steps.size}个步骤")
        repo.setStatus("执行中：${task.name}")
        ensureRunRecord(task, recordId)

        // 打开目标 app
        val intent = packageManager.getLaunchIntentForPackage(task.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent == null) {
            Log.w(TAG, "未找到应用: ${task.packageName}")
            repo.setStatus("未找到应用：${task.packageName}")
            updateRunRecord(recordId, TaskRunStatus.Failed, "未找到应用：${task.packageName}")
            return
        }
        startActivity(intent)

        // 等待目标 app 进入前台
        if (!waitForPackage(task.packageName, task.launchDelay + 8000)) {
            Log.w(TAG, "应用未进入前台: ${task.packageName}")
            repo.setStatus("应用未进入前台：${task.packageName}")
            updateRunRecord(recordId, TaskRunStatus.Failed, "应用未进入前台")
            return
        }
        delay(task.launchDelay)

        // 执行步骤
        for ((i, step) in task.steps.withIndex()) {
            Log.i(TAG, "步骤${i+1}: $step")
            val ok = when (step) {
                is TapStep -> {
                    Log.i(TAG, "点击 (${step.x}, ${step.y})")
                    tap(step.x.toFloat(), step.y.toFloat())
                }
                is WaitStep -> { delay(step.ms); true }
            }
            if (!ok) {
                Log.w(TAG, "步骤${i+1}失败")
                repo.setStatus("失败：${task.name} 步骤${i + 1}")
                updateRunRecord(recordId, TaskRunStatus.Failed, "步骤${i + 1}失败")
                return
            }
            if (step is TapStep) {
                Log.i(TAG, "步骤${i+1}成功，等待${step.delayAfter}ms")
                delay(step.delayAfter)
            }
        }
        Log.i(TAG, "任务完成: ${task.name}")
        repo.setStatus("完成：${task.name}")
        updateRunRecord(recordId, TaskRunStatus.Success, "执行完成")

        // 重新调度
        if (task.enabled) {
            TaskScheduler(applicationContext).schedule(task)
        }
    }

    private suspend fun ensureRunRecord(task: SignTask, recordId: String?) {
        if (recordId != null) return
        repo.addRunRecord(
            TaskRunRecord(
                taskId = task.id,
                taskName = task.name.ifBlank { "未命名任务" },
                packageName = task.packageName,
                status = TaskRunStatus.Pending,
                message = "等待执行",
            )
        )
    }

    private suspend fun updateRunRecord(recordId: String?, status: TaskRunStatus, message: String) {
        val id = recordId ?: return
        val current = repo.loadRecords().firstOrNull { it.id == id } ?: return
        repo.updateRunRecord(current.copy(status = status, message = message, runAt = System.currentTimeMillis()))
    }

    private suspend fun waitForPackage(pkg: String, timeoutMs: Long): Boolean {
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            val current = rootInActiveWindow?.packageName?.toString()
            if (current == pkg) return true
            delay(300)
        }
        return false
    }

    private suspend fun tap(x: Float, y: Float): Boolean = suspendCancellableCoroutine { cont ->
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        val dispatched = dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(g: GestureDescription?) {
                Log.i(TAG, "手势完成: ($x, $y)")
                if (cont.isActive) cont.resume(true)
            }
            override fun onCancelled(g: GestureDescription?) {
                Log.w(TAG, "手势取消: ($x, $y)")
                if (cont.isActive) cont.resume(false)
            }
        }, null)
        if (!dispatched) {
            Log.e(TAG, "dispatchGesture 返回 false — 无障碍服务可能没有手势权限")
            if (cont.isActive) cont.resume(false)
        }
    }

    /** 录制时回放点击到底层 app（fire-and-forget，不阻塞） */
    fun replayTap(x: Float, y: Float) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        dispatchGesture(gesture, null, null)
    }

    companion object {
        private const val TAG = "SignA11y"
        @Volatile var instance: SignAccessibilityService? = null
            private set

        fun enqueue(taskId: String, recordId: String? = null, onDone: (() -> Unit)? = null): Boolean {
            val svc = instance ?: return false
            svc.execute(taskId, recordId, onDone)
            return true
        }
    }
}
