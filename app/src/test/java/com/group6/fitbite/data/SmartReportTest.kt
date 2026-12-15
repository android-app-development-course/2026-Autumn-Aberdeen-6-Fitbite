package com.group6.fitbite.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class SmartReportTest {
    private fun snapshot(days: List<ReportDay>) = ReportSnapshot(
        generatedAt = LocalDateTime.of(2026, 11, 25, 12, 0),
        weekStart = LocalDate.of(2026, 11, 19),
        weekEnd = LocalDate.of(2026, 11, 25),
        goalKcal = 2200,
        goalStyle = "灵活记录",
        days = days,
        foodLines = emptyList()
    )

    private fun day(offset: Long, kcal: Int?, protein: Int = 0, carbs: Int = 0, fat: Int = 0) =
        ReportDay(
            date = LocalDate.of(2026, 11, 19).plusDays(offset),
            plannedKcal = 2000,
            actualKcal = kcal,
            recordCount = if (kcal == null) 0 else 2,
            protein = protein,
            carbs = carbs,
            fat = fat
        )

    @Test
    fun averageUsesOnlyDaysWithActualRecords() {
        val report = snapshot(listOf(
            day(0, 1000, 60, 100, 30),
            day(1, null),
            day(2, 500, 20, 40, 10)
        ))

        assertEquals(2, report.recordedDays)
        assertEquals(1500, report.totalActualKcal)
        assertEquals(750, report.averageActualKcal)
    }

    @Test
    fun macroTotalsSumAcrossRecordedDays() {
        val report = snapshot(listOf(
            day(0, 1000, 60, 100, 30),
            day(1, 800, 50, 80, 20),
            day(2, null, 999, 999, 999)
        ))

        assertEquals(110, report.totalProtein)
        assertEquals(180, report.totalCarbs)
        assertEquals(50, report.totalFat)
    }
}