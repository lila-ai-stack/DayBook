package com.lilarai.daybook.data.model

import com.google.firebase.firestore.DocumentSnapshot
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class TaskPriority(val displayName: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low");

    companion object {
        fun fromString(value: String?): TaskPriority {
            if (value == null) return MEDIUM
            val cleaned = value.trim().uppercase()
            return entries.find { it.name == cleaned || it.displayName.uppercase() == cleaned } ?: MEDIUM
        }
    }
}

enum class TaskRecurrence(val displayName: String) {
    NONE("Does not repeat"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    ANNUALLY("Annually");

    companion object {
        fun fromString(value: String?): TaskRecurrence {
            if (value == null) return NONE
            val cleaned = value.trim().uppercase()
            return entries.find { it.name == cleaned || it.displayName.uppercase() == cleaned } ?: NONE
        }
    }
}

enum class ReminderLeadTime(val minutes: Int, val displayName: String) {
    AT_TIME(0, "At time of event"),
    FIVE_MINS(5, "5 minutes before"),
    TEN_MINS(10, "10 minutes before"),
    FIFTEEN_MINS(15, "15 minutes before"),
    THIRTY_MINS(30, "30 minutes before"),
    ONE_HOUR(60, "1 hour before");

    companion object {
        fun fromMinutes(mins: Int?): ReminderLeadTime {
            if (mins == null) return TEN_MINS
            return entries.find { it.minutes == mins } ?: TEN_MINS
        }
    }
}

data class SubTaskItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val completed: Boolean = false
)

data class TaskItem(
    val id: String,
    val title: String,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val scheduled: String? = null,
    val completed: Boolean = false,
    val recurrence: TaskRecurrence = TaskRecurrence.NONE,
    val reminderLeadMinutes: Int = 10,
    val tag: String? = null,
    val subTasks: List<SubTaskItem> = emptyList(),
    val completedAt: String? = null
) {
    fun toRestFields(): JsonObject {
        val fields = JsonObject()
        fields.add("id", JsonObject().apply { addProperty("stringValue", id) })
        fields.add("title", JsonObject().apply { addProperty("stringValue", title) })
        fields.add("priority", JsonObject().apply { addProperty("stringValue", priority.displayName) })
        if (scheduled != null) {
            fields.add("scheduled", JsonObject().apply { addProperty("stringValue", scheduled) })
        } else {
            fields.add("scheduled", JsonObject().apply { addProperty("nullValue", "NULL_VALUE") })
        }
        fields.add("completed", JsonObject().apply { addProperty("booleanValue", completed) })
        fields.add("recurrence", JsonObject().apply { addProperty("stringValue", recurrence.name) })
        fields.add("reminder_lead_minutes", JsonObject().apply { addProperty("integerValue", reminderLeadMinutes) })

        if (!tag.isNullOrBlank()) {
            fields.add("tag", JsonObject().apply { addProperty("stringValue", tag) })
        }

        if (completedAt != null) {
            fields.add("completed_at", JsonObject().apply { addProperty("stringValue", completedAt) })
        }

        if (subTasks.isNotEmpty()) {
            val arrayJson = JsonArray()
            subTasks.forEach { sub ->
                val subObj = JsonObject()
                subObj.addProperty("id", sub.id)
                subObj.addProperty("title", sub.title)
                subObj.addProperty("completed", sub.completed)
                arrayJson.add(subObj)
            }
            fields.add("sub_tasks_json", JsonObject().apply { addProperty("stringValue", arrayJson.toString()) })
        }

        return fields
    }

    fun getNextRecurrenceScheduled(): String? {
        if (recurrence == TaskRecurrence.NONE) return scheduled

        val currentMillis = parseScheduledMillis(scheduled)
        val cal = Calendar.getInstance()
        if (currentMillis != Long.MAX_VALUE && currentMillis != Long.MAX_VALUE - 1) {
            cal.timeInMillis = currentMillis
        }

        when (recurrence) {
            TaskRecurrence.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            TaskRecurrence.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            TaskRecurrence.MONTHLY -> cal.add(Calendar.MONTH, 1)
            TaskRecurrence.ANNUALLY -> cal.add(Calendar.YEAR, 1)
            TaskRecurrence.NONE -> return scheduled
        }

        val hasTime = scheduled?.contains(":") == true
        return if (hasTime) {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(cal.time)
        } else {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        }
    }

    companion object {
        fun parseScheduledMillis(scheduled: String?): Long {
            if (scheduled.isNullOrBlank()) return Long.MAX_VALUE
            val parsers = listOf(
                SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US),
                SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US),
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US),
                SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US),
                SimpleDateFormat("yyyy-MM-dd", Locale.US),
                SimpleDateFormat("MMM d, yyyy h:mm a", Locale.US),
                SimpleDateFormat("MMM d, yyyy", Locale.US)
            )
            for (parser in parsers) {
                try {
                    val d = parser.parse(scheduled.trim())
                    if (d != null) return d.time
                } catch (_: Exception) {}
            }
            return Long.MAX_VALUE - 1
        }

        val SCHEDULED_DATE_TIME_COMPARATOR: Comparator<TaskItem> =
            compareBy<TaskItem> { parseScheduledMillis(it.scheduled) }
                .thenBy { it.priority.ordinal }
                .thenBy { it.title.lowercase(Locale.ROOT) }

        val COMPLETED_TASK_COMPARATOR: Comparator<TaskItem> = compareByDescending<TaskItem> {
            parseScheduledMillis(it.completedAt ?: it.scheduled)
        }.thenBy { it.title.lowercase(Locale.ROOT) }

        val PRIORITY_AND_SCHEDULED_COMPARATOR: Comparator<TaskItem> = SCHEDULED_DATE_TIME_COMPARATOR

        fun fromSnapshot(snapshot: DocumentSnapshot): TaskItem {
            val id = snapshot.id
            val title = snapshot.getString("title") ?: ""
            val priorityStr = snapshot.getString("priority")
            val priority = TaskPriority.fromString(priorityStr)

            val scheduledRaw = snapshot.get("scheduled")
            val scheduled = when (scheduledRaw) {
                is String -> scheduledRaw
                is com.google.firebase.Timestamp -> SimpleDateFormat("yyyy-MM-dd", Locale.US).format(scheduledRaw.toDate())
                else -> scheduledRaw?.toString()
            }

            val completedRaw = snapshot.get("completed")
            val completed = when (completedRaw) {
                is Boolean -> completedRaw
                is String -> completedRaw.equals("true", ignoreCase = true)
                is Number -> completedRaw.toInt() != 0
                else -> false
            }

            val recurrenceStr = snapshot.getString("recurrence")
            val recurrence = TaskRecurrence.fromString(recurrenceStr)

            val reminderLeadMinutesRaw = snapshot.get("reminder_lead_minutes") ?: snapshot.get("reminderLeadMinutes")
            val reminderLeadMinutes = when (reminderLeadMinutesRaw) {
                is Number -> reminderLeadMinutesRaw.toInt()
                is String -> reminderLeadMinutesRaw.toIntOrNull() ?: 10
                else -> 10
            }

            val tag = snapshot.getString("tag")
            val completedAt = snapshot.getString("completed_at") ?: snapshot.getString("completedAt")

            val subTasksRaw = snapshot.get("sub_tasks") ?: snapshot.get("sub_tasks_json") ?: snapshot.get("subTasks")
            val subTasksList = mutableListOf<SubTaskItem>()
            if (subTasksRaw is List<*>) {
                for (item in subTasksRaw) {
                    if (item is Map<*, *>) {
                        val sId = item["id"]?.toString() ?: UUID.randomUUID().toString()
                        val sTitle = item["title"]?.toString() ?: ""
                        val sComp = item["completed"] as? Boolean ?: false
                        if (sTitle.isNotBlank()) {
                            subTasksList.add(SubTaskItem(sId, sTitle, sComp))
                        }
                    }
                }
            } else if (subTasksRaw is String && subTasksRaw.startsWith("[")) {
                try {
                    val parsed = JsonParser.parseString(subTasksRaw).asJsonArray
                    parsed.forEach { el ->
                        if (el.isJsonObject) {
                            val obj = el.asJsonObject
                            val sId = obj.get("id")?.asString ?: UUID.randomUUID().toString()
                            val sTitle = obj.get("title")?.asString ?: ""
                            val sComp = obj.get("completed")?.asBoolean ?: false
                            if (sTitle.isNotBlank()) {
                                subTasksList.add(SubTaskItem(sId, sTitle, sComp))
                            }
                        }
                    }
                } catch (_: Exception) {}
            }

            return TaskItem(
                id = id,
                title = title,
                priority = priority,
                scheduled = scheduled,
                completed = completed,
                recurrence = recurrence,
                reminderLeadMinutes = reminderLeadMinutes,
                tag = tag,
                subTasks = subTasksList,
                completedAt = completedAt
            )
        }
    }
}
