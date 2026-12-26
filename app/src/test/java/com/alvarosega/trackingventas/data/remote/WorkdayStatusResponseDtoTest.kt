package com.alvarosega.trackingventas.data.remote

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkdayStatusResponseDtoTest {

    private val gson = Gson()

    @Test
    fun parsesAllFieldsAndEnablesWhenWithinWorkingSchedule() {
        val json = """
            {
              "server_time": "2026-04-20 08:15:00",
              "route": "TDB 7A",
              "is_working_day": true,
              "start_time": "07:20",
              "end_time": "19:00",
              "limit_time": "19:00",
              "within_schedule": true,
              "is_active": true,
              "status": "active",
              "action": "KEEP_TRACKING",
              "work_date": "2026-04-20"
            }
        """.trimIndent()

        val dto = gson.fromJson(json, WorkdayStatusResponseDto::class.java)

        assertEquals("2026-04-20 08:15:00", dto.serverTime)
        assertEquals("TDB 7A", dto.route)
        assertEquals(true, dto.isWorkingDay)
        assertEquals("07:20", dto.startTime)
        assertEquals("19:00", dto.endTime)
        assertEquals("19:00", dto.limitTime)
        assertEquals(true, dto.withinSchedule)
        assertTrue(dto.isActive)
        assertEquals("active", dto.status)
        assertEquals("KEEP_TRACKING", dto.action)
        assertEquals("2026-04-20", dto.workDate)
        assertTrue(dto.isOperationallyActive())
        assertEquals("07:20 - 19:00", dto.formattedScheduleRange())
    }

    @Test
    fun ignoresTrackingActionsAndReliesOnlyOnScheduleFlags() {
        val stopActionWithinSchedule = WorkdayStatusResponseDto(
            isActive = true,
            withinSchedule = true,
            isWorkingDay = true,
            action = "STOP_TRACKING"
        )
        assertTrue(stopActionWithinSchedule.isOperationallyActive())

        val keepActionOutOfSchedule = WorkdayStatusResponseDto(
            isActive = true,
            withinSchedule = false,
            isWorkingDay = true,
            action = "KEEP_TRACKING"
        )
        assertFalse(keepActionOutOfSchedule.isOperationallyActive())

        val inactiveDto = WorkdayStatusResponseDto(
            isActive = false,
            withinSchedule = true,
            isWorkingDay = true,
            action = "KEEP_TRACKING"
        )
        assertFalse(inactiveDto.isOperationallyActive())

        val nonWorkingDayDto = WorkdayStatusResponseDto(
            isActive = true,
            withinSchedule = true,
            isWorkingDay = false,
            action = "KEEP_TRACKING"
        )
        assertFalse(nonWorkingDayDto.isOperationallyActive())
    }

    @Test
    fun normalizesSecondsInScheduleRangeAndFallsBackToLimitTime() {
        val withSeconds = WorkdayStatusResponseDto(
            startTime = "07:20:00",
            endTime = "19:00:00"
        )
        assertEquals("07:20 - 19:00", withSeconds.formattedScheduleRange())

        val fallbackLimit = WorkdayStatusResponseDto(
            limitTime = "18:30"
        )
        assertEquals("18:30", fallbackLimit.formattedScheduleRange())
    }
}
