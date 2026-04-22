package com.autosign.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.autosign.service.TaskRunnerService

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("taskId") ?: return
        TaskRunnerService.start(context, taskId)
    }
}
