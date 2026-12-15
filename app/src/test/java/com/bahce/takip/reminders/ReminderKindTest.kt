package com.bahce.takip.reminders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderKindTest {

    @Test
    fun `yarın için 1 gün önce bildirimi`() {
        assertEquals(NotificationHelper.KIND_DAY_BEFORE, reminderKindFor(1))
    }

    @Test
    fun `bugün için tarih günü bildirimi`() {
        assertEquals(NotificationHelper.KIND_DUE_DAY, reminderKindFor(0))
    }

    @Test
    fun `son 7 gündeki gecikmeler için gecikti bildirimi`() {
        for (days in 1..OVERDUE_MAX_DAYS) {
            assertEquals("$days gün gecikme", NotificationHelper.KIND_OVERDUE, reminderKindFor(-days))
        }
    }

    @Test
    fun `daha eski gecikmeler ve uzak tarihler için bildirim yok`() {
        assertNull(reminderKindFor(-(OVERDUE_MAX_DAYS + 1)))
        assertNull(reminderKindFor(-365))
        assertNull(reminderKindFor(2))
        assertNull(reminderKindFor(30))
    }
}
