package com.autosign.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.autosign.R
import com.autosign.model.TaskRunRecord
import com.autosign.model.TaskRunStatus
import com.autosign.model.TaskRepository
import kotlinx.coroutines.runBlocking

class TaskRunnerService : Service() {
    private val repo by lazy { TaskRepository(applicationContext) }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        startForeground(NOTIF_ID, buildNotif("正在执行签到…"))
        val taskId = intent?.getStringExtra("taskId").orEmpty()
        if (taskId.isEmpty()) { stopSelf(startId); return START_NOT_STICKY }

        val task = runBlocking { repo.loadAll().find { it.id == taskId } }
        val runRecord = task?.let {
            TaskRunRecord(
                taskId = it.id,
                taskName = it.name.ifBlank { "未命名任务" },
                packageName = it.packageName,
                status = TaskRunStatus.Pending,
                message = "等待执行",
            )
        }
        if (runRecord != null) {
            runBlocking { repo.addRunRecord(runRecord) }
        }

        val ok = SignAccessibilityService.enqueue(taskId, runRecord?.id) {
            // 任务执行完毕回调，停止前台服务
            stopSelf(startId)
        }
        if (!ok) {
            val message = "无障碍服务未连接，请先开启"
            repo.setStatus(message)
            if (runRecord != null) {
                runBlocking {
                    repo.updateRunRecord(
                        runRecord.copy(
                            status = TaskRunStatus.Failed,
                            message = message,
                        )
                    )
                }
            }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotif(text: String): Notification =
        NotificationCompat.Builder(this, CH_ID)
            .setContentTitle("自动签到")
            .setContentText(text)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(true)
            .build()

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val ch = NotificationChannel(CH_ID, "签到执行", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    companion object {
        private const val CH_ID = "sign_runner"
        private const val NOTIF_ID = 9001

        fun start(context: Context, taskId: String) {
            val intent = Intent(context, TaskRunnerService::class.java).putExtra("taskId", taskId)
            androidx.core.content.ContextCompat.startForegroundService(context, intent)
        }
    }
}
