package com.autosign.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class TimeRange(
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 9,
    val endMinute: Int = 30,
) {
    fun randomMinute(): Int {
        val s = startHour * 60 + startMinute
        val e = endHour * 60 + endMinute
        return if (e > s) (s..e).random() else s
    }
    fun format(): String = String.format("%02d:%02d - %02d:%02d", startHour, startMinute, endHour, endMinute)
}

@Serializable
data class WeekdayMask(val mask: Int = 0x1F) { // 默认周一到周五
    fun isSelected(day: Int) = (mask and (1 shl day)) != 0
    fun toggle(day: Int) = WeekdayMask(mask xor (1 shl day))
    fun label(): String {
        val names = listOf("一", "二", "三", "四", "五", "六", "日")
        val sel = names.filterIndexed { i, _ -> isSelected(i) }
        return when {
            sel.size == 7 -> "每天"
            sel.size == 5 && (0..4).all { isSelected(it) } -> "工作日"
            sel.isEmpty() -> "无"
            else -> sel.joinToString("")
        }
    }
}

@Serializable
sealed interface Step {
    val id: String
}

@Serializable
@SerialName("tap")
data class TapStep(
    override val id: String = UUID.randomUUID().toString(),
    val x: Int = 0,
    val y: Int = 0,
    val label: String = "",
    val delayAfter: Long = 1500, // 点击后等待毫秒，默认1.5秒
) : Step

@Serializable
@SerialName("wait")
data class WaitStep(
    override val id: String = UUID.randomUUID().toString(),
    val ms: Long = 1500,
) : Step

@Serializable
data class SignTask(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val enabled: Boolean = true,
    val packageName: String = "",
    val timeRange: TimeRange = TimeRange(),
    val randomTime: Boolean = true,
    val weekdays: WeekdayMask = WeekdayMask(),
    val launchDelay: Long = 3000,
    val steps: List<Step> = emptyList(),
)

@Serializable
enum class TaskRunStatus {
    Pending,
    Success,
    Failed,
}

@Serializable
data class TaskRunRecord(
    val id: String = UUID.randomUUID().toString(),
    val taskId: String,
    val taskName: String,
    val packageName: String,
    val runAt: Long = System.currentTimeMillis(),
    val status: TaskRunStatus,
    val message: String = "",
)
