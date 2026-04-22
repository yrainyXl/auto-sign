package com.autosign.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.autosign.model.SignTask
import com.autosign.model.WeekdayMask
import com.autosign.receiver.AlarmReceiver
import java.util.Calendar

class TaskScheduler(context: Context) {
    private val ctx = context.applicationContext
    private val alarmManager = ctx.getSystemService(AlarmManager::class.java)

    fun schedule(task: SignTask) {
        val triggerAt = nextTrigger(task)
        val pi = pendingIntent(task.id)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
        Log.i(TAG, "调度 ${task.name} -> ${java.text.SimpleDateFormat("MM-dd HH:mm").format(java.util.Date(triggerAt))}")
    }

    fun cancel(taskId: String) {
        alarmManager.cancel(pendingIntent(taskId))
    }

    fun rescheduleAll(tasks: List<SignTask>) {
        tasks.forEach { cancel(it.id); if (it.enabled) schedule(it) }
    }

    private fun nextTrigger(task: SignTask): Long {
        val now = Calendar.getInstance()
        val minute = if (task.randomTime) task.timeRange.randomMinute()
                     else task.timeRange.startHour * 60 + task.timeRange.startMinute
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, minute / 60)
            set(Calendar.MINUTE, minute % 60)
            set(Calendar.SECOND, (0..30).random())
            set(Calendar.MILLISECOND, 0)
        }
        // 如果今天的时间已过，从明天开始找
        if (!target.after(now)) target.add(Calendar.DAY_OF_YEAR, 1)
        // 找下一个启用的星期
        for (i in 0 until 7) {
            val dow = target.get(Calendar.DAY_OF_WEEK) // Sunday=1
            val idx = if (dow == Calendar.SUNDAY) 6 else dow - 2 // 转成 0=周一
            if (task.weekdays.isSelected(idx)) return target.timeInMillis
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    private fun pendingIntent(taskId: String): PendingIntent {
        val intent = Intent(ctx, AlarmReceiver::class.java)
            .setAction("com.autosign.RUN")
            .putExtra("taskId", taskId)
        return PendingIntent.getBroadcast(ctx, taskId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    companion object { private const val TAG = "Scheduler" }
}
