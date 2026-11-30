package com.lilarai.daybook

import com.lilarai.daybook.util.TaskReminderScheduler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class TaskReminderSchedulerTest {

    @Test
    fun testCalculateTriggerMillis_withExactTime() {
        val scheduled = "2026-12-25 14:30"
        val trigger = TaskReminderScheduler.calculateTriggerMillis(scheduled)

        assertNotNull("Trigger time should not be null for valid date and time", trigger)

        val cal = Calendar.getInstance().apply {
            timeInMillis = trigger!!
        }

        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, cal.get(Calendar.MONTH))
        assertEquals(25, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(14, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(20, cal.get(Calendar.MINUTE)) // 10 minutes before 14:30
    }

    @Test
    fun testCalculateTriggerMillis_withDateOnly_defaultsTo10MinsBefore9AM() {
        val scheduled = "2026-12-25"
        val trigger = TaskReminderScheduler.calculateTriggerMillis(scheduled)

        assertNotNull("Trigger time should not be null for date-only", trigger)

        val cal = Calendar.getInstance().apply {
            timeInMillis = trigger!!
        }

        assertEquals(2026, cal.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, cal.get(Calendar.MONTH))
        assertEquals(25, cal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(50, cal.get(Calendar.MINUTE)) // 10 minutes before 09:00 AM
    }

    @Test
    fun testCalculateTriggerMillis_nullOrBlank() {
        assertNull(TaskReminderScheduler.calculateTriggerMillis(null))
        assertNull(TaskReminderScheduler.calculateTriggerMillis(""))
        assertNull(TaskReminderScheduler.calculateTriggerMillis("   "))
    }

    @Test
    fun testCalculateTriggerMillis_invalidFormat() {
        assertNull(TaskReminderScheduler.calculateTriggerMillis("invalid-date-string"))
    }
}
