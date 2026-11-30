package com.lilarai.daybook

import com.lilarai.daybook.data.model.TaskItem
import com.lilarai.daybook.data.model.TaskPriority
import com.lilarai.daybook.data.model.TaskRecurrence
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskSortingTest {

    @Test
    fun testSortingByScheduledDateTimeNotPriority() {
        val taskLowEarly = TaskItem(id = "1", title = "Low priority early date", priority = TaskPriority.LOW, scheduled = "2026-11-10 09:00")
        val taskHighLater = TaskItem(id = "2", title = "High priority late date", priority = TaskPriority.HIGH, scheduled = "2026-11-12 16:00")
        val taskMediumMiddle = TaskItem(id = "3", title = "Medium priority mid date", priority = TaskPriority.MEDIUM, scheduled = "2026-11-11 11:00")
        val taskHighUnscheduled = TaskItem(id = "4", title = "High priority unscheduled", priority = TaskPriority.HIGH, scheduled = null)

        val unsortedList = listOf(taskHighLater, taskLowEarly, taskHighUnscheduled, taskMediumMiddle)
        val sortedList = unsortedList.sortedWith(TaskItem.SCHEDULED_DATE_TIME_COMPARATOR)

        val expectedOrder = listOf(
            taskLowEarly,           // 2026-11-10 09:00 (earliest date & time, despite Low priority)
            taskMediumMiddle,       // 2026-11-11 11:00
            taskHighLater,          // 2026-11-12 16:00
            taskHighUnscheduled     // Unscheduled (last)
        )

        assertEquals(expectedOrder.map { it.id }, sortedList.map { it.id })
    }

    @Test
    fun testDifferentDateFormats() {
        val t1 = TaskItem(id = "1", title = "Task 1", priority = TaskPriority.HIGH, scheduled = "2026-11-10")
        val t2 = TaskItem(id = "2", title = "Task 2", priority = TaskPriority.HIGH, scheduled = "2026-11-11 08:30")
        val t3 = TaskItem(id = "3", title = "Task 3", priority = TaskPriority.HIGH, scheduled = "2026-11-11 18:30")

        val sorted = listOf(t3, t1, t2).sortedWith(TaskItem.SCHEDULED_DATE_TIME_COMPARATOR)
        assertEquals(listOf("1", "2", "3"), sorted.map { it.id })
    }

    @Test
    fun testRecurrenceNextDateCalculation() {
        val dailyTask = TaskItem(id = "1", title = "Daily Task", scheduled = "2026-11-10 09:00", recurrence = TaskRecurrence.DAILY)
        assertEquals("2026-11-11 09:00", dailyTask.getNextRecurrenceScheduled())

        val weeklyTask = TaskItem(id = "2", title = "Weekly Task", scheduled = "2026-11-10", recurrence = TaskRecurrence.WEEKLY)
        assertEquals("2026-11-17", weeklyTask.getNextRecurrenceScheduled())

        val monthlyTask = TaskItem(id = "3", title = "Monthly Task", scheduled = "2026-11-10 14:30", recurrence = TaskRecurrence.MONTHLY)
        assertEquals("2026-12-10 14:30", monthlyTask.getNextRecurrenceScheduled())

        val annualTask = TaskItem(id = "4", title = "Annual Task", scheduled = "2026-11-10", recurrence = TaskRecurrence.ANNUALLY)
        assertEquals("2027-11-10", annualTask.getNextRecurrenceScheduled())
    }
}
