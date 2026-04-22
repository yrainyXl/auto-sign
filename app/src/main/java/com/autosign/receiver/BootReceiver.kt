package com.autosign.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.autosign.model.TaskRepository
import com.autosign.service.TaskScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        CoroutineScope(Dispatchers.IO).launch {
            val repo = TaskRepository(context)
            val tasks = repo.loadAll()
            TaskScheduler(context).rescheduleAll(tasks)
            repo.setStatus("开机恢复调度：${tasks.count { it.enabled }} 个任务")
        }
    }
}
