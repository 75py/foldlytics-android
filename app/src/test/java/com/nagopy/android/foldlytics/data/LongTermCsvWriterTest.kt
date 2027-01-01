package com.nagopy.android.foldlytics.data

import com.nagopy.android.foldlytics.model.DailyPostureSummary
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LongTermCsvWriterTest {
    @Test
    fun exportsEveryDailyRowAcrossThreeYearsInDateOrder() {
        val zoneId = ZoneOffset.UTC
        val firstDate = LocalDate.of(2023, 1, 1)
        val summaries = (0L until 1_095L).map { offset ->
            val date = firstDate.plusDays(offset)
            val start = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
            DailyPostureSummary(
                dayStartMillis = start,
                dayEndMillis = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli(),
                zoneId = zoneId.id,
                coverMillis = 1_000L,
                innerMillis = 3_000L,
                excludedMillis = 1_000L,
                openedCount = 2,
                closedCount = 3,
                evidenceGapCount = 4,
            )
        }.reversed()
        val output = StringBuilder()

        LongTermCsvWriter.write(summaries, output)

        val lines = output.lineSequence().filter(String::isNotEmpty).toList()
        assertEquals(1_096, lines.size)
        assertTrue(lines.last().startsWith("\"2025-12-30\",\"Z\""))
        assertEquals(
            "date,zone_id,day_start_millis,day_end_millis,cover_millis,inner_millis," +
                "classified_millis,excluded_millis,inner_ratio,posture_coverage_ratio," +
                "opened_count,closed_count,evidence_gap_count",
            lines[0],
        )
        assertEquals(
            "\"2023-01-01\",\"Z\",1672531200000,1672617600000,1000,3000," +
                "4000,1000,0.750000,0.800000,2,3,4",
            lines[1],
        )
    }
}
