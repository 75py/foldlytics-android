package com.nagopy.android.foldlytics.data

import com.nagopy.android.foldlytics.model.DailyPostureSummary
import com.nagopy.android.foldlytics.model.LongTermPeriod
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class LongTermAnalyzerTest {
    private val analyzer = LongTermAnalyzer()
    private val zoneId = ZoneOffset.UTC

    @Test
    fun aggregatesSelectedDaysAndBuildsDailyBuckets() {
        val endDate = LocalDate.of(2026, 1, 8)
        val summaries = (1..7).map { index ->
            summary(
                date = LocalDate.of(2026, 1, index),
                coverMillis = 1_000L,
                innerMillis = 2_000L,
                openedCount = index,
            )
        }

        val result = analyzer.analyze(
            summaries = summaries,
            period = LongTermPeriod.DAYS_7,
            rangeEndMillis = endDate.atStartOfDay(zoneId).toInstant().toEpochMilli(),
            zoneId = zoneId,
        )

        assertEquals(7, result.buckets.size)
        assertEquals(7_000L, result.coverMillis)
        assertEquals(14_000L, result.innerMillis)
        assertEquals(28, result.openedCount)
        assertEquals(7, result.observedDayCount)
        assertEquals(7, result.innerUsedDayCount)
    }

    @Test
    fun groupsNinetyDaysIntoWeeklyBuckets() {
        val endDate = LocalDate.of(2026, 4, 1)

        val result = analyzer.analyze(
            summaries = emptyList(),
            period = LongTermPeriod.DAYS_90,
            rangeEndMillis = endDate.atStartOfDay(zoneId).toInstant().toEpochMilli(),
            zoneId = zoneId,
        )

        assertEquals(13, result.buckets.size)
    }

    @Test
    fun aggregatesThreeYearsWithoutDurationOverflow() {
        val firstDate = LocalDate.of(2023, 1, 1)
        val summaries = (0L until 1_095L).map { offset ->
            summary(
                date = firstDate.plusDays(offset),
                coverMillis = 20_000_000L,
                innerMillis = 10_000_000L,
                openedCount = 1,
            )
        }
        val rangeEnd = firstDate.plusDays(1_095L)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        val result = analyzer.analyze(
            summaries = summaries,
            period = LongTermPeriod.DAYS_1095,
            rangeEndMillis = rangeEnd,
            zoneId = zoneId,
        )

        assertEquals(1_095, result.calendarDayCount)
        assertEquals(1_095, result.observedDayCount)
        assertEquals(21_900_000_000L, result.coverMillis)
        assertEquals(10_950_000_000L, result.innerMillis)
        assertEquals(36, result.buckets.size)
    }

    @Test
    fun comparesFirstAndRecentThirtyDayInnerRatiosAfterSixtyDays() {
        val firstDate = LocalDate.of(2026, 1, 1)
        val summaries = (0L until 60L).map { offset ->
            val recent = offset >= 30L
            summary(
                date = firstDate.plusDays(offset),
                coverMillis = if (recent) 1_000L else 3_000L,
                innerMillis = if (recent) 3_000L else 1_000L,
                openedCount = 1,
            )
        }
        val rangeEnd = firstDate.plusDays(60)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        val result = analyzer.analyze(
            summaries = summaries,
            period = LongTermPeriod.DAYS_90,
            rangeEndMillis = rangeEnd,
            zoneId = zoneId,
        )

        assertEquals(0.25f, result.firstThirtyDayInnerRatio ?: 0f, 0f)
        assertEquals(0.75f, result.recentThirtyDayInnerRatio ?: 0f, 0f)
        assertEquals(0.5f, result.thirtyDayInnerRatioDelta ?: 0f, 0f)
    }

    @Test
    fun usesRecordingStartForComparisonAcrossSelectedDisplayRanges() {
        val recordingStart = LocalDate.of(2026, 1, 1)
        val summaries = listOf(
            summary(
                date = recordingStart.minusDays(1L),
                coverMillis = 0L,
                innerMillis = 0L,
                openedCount = 0,
                evidenceGapCount = 1,
            ),
            summary(
                date = recordingStart,
                coverMillis = 0L,
                innerMillis = 0L,
                excludedMillis = 4_000L,
                openedCount = 0,
            ),
            summary(
                date = recordingStart.plusDays(29L),
                coverMillis = 3_000L,
                innerMillis = 1_000L,
                openedCount = 1,
            ),
            summary(
                date = recordingStart.plusDays(30L),
                coverMillis = 2_000L,
                innerMillis = 2_000L,
                openedCount = 1,
            ),
            summary(
                date = recordingStart.plusDays(119L),
                coverMillis = 1_000L,
                innerMillis = 3_000L,
                openedCount = 1,
            ),
        )
        val recordingEnd = recordingStart.plusDays(120L)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
        val presetResults = listOf(
            LongTermPeriod.DAYS_7,
            LongTermPeriod.DAYS_30,
            LongTermPeriod.DAYS_90,
            LongTermPeriod.DAYS_365,
        ).map { period ->
            analyzer.analyze(
                summaries = summaries,
                period = period,
                rangeEndMillis = recordingEnd,
                zoneId = zoneId,
            )
        }
        val customResult = analyzer.analyzeRange(
            summaries = summaries,
            rangeStartMillis = recordingStart.plusDays(20L)
                .atStartOfDay(zoneId)
                .toInstant()
                .toEpochMilli(),
            rangeEndMillis = recordingStart.plusDays(40L)
                .atStartOfDay(zoneId)
                .toInstant()
                .toEpochMilli(),
            recordingEndMillis = recordingEnd,
            zoneId = zoneId,
        )

        (presetResults + customResult).forEach { result ->
            assertEquals(0.25f, result.firstThirtyDayInnerRatio ?: 0f, 0f)
            assertEquals(0.75f, result.recentThirtyDayInnerRatio ?: 0f, 0f)
        }
    }

    @Test
    fun omitsComparisonWhenFirstThirtyDaysOnlyContainUnknownTime() {
        val firstDate = LocalDate.of(2026, 1, 1)
        val summaries = listOf(
            summary(
                date = firstDate,
                coverMillis = 0L,
                innerMillis = 0L,
                excludedMillis = 4_000L,
                openedCount = 0,
            ),
            summary(
                date = firstDate.plusDays(59L),
                coverMillis = 1_000L,
                innerMillis = 3_000L,
                openedCount = 1,
            ),
        )
        val rangeEnd = firstDate.plusDays(60L)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        val result = analyzer.analyze(
            summaries = summaries,
            period = LongTermPeriod.DAYS_90,
            rangeEndMillis = rangeEnd,
            zoneId = zoneId,
        )

        assertNull(result.firstThirtyDayInnerRatio)
        assertNull(result.recentThirtyDayInnerRatio)
        assertNull(result.thirtyDayInnerRatioDelta)
    }

    @Test
    fun omitsComparisonWhenRecentThirtyDaysOnlyContainUnknownTime() {
        val firstDate = LocalDate.of(2026, 1, 1)
        val summaries = listOf(
            summary(
                date = firstDate,
                coverMillis = 3_000L,
                innerMillis = 1_000L,
                openedCount = 1,
            ),
            summary(
                date = firstDate.plusDays(59L),
                coverMillis = 0L,
                innerMillis = 0L,
                excludedMillis = 4_000L,
                openedCount = 0,
            ),
        )
        val rangeEnd = firstDate.plusDays(60L)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        val result = analyzer.analyze(
            summaries = summaries,
            period = LongTermPeriod.DAYS_90,
            rangeEndMillis = rangeEnd,
            zoneId = zoneId,
        )

        assertNull(result.firstThirtyDayInnerRatio)
        assertNull(result.recentThirtyDayInnerRatio)
        assertNull(result.thirtyDayInnerRatioDelta)
    }

    @Test
    fun omitsComparisonBeforeSixtyCalendarDays() {
        val firstDate = LocalDate.of(2026, 1, 1)
        val summaries = listOf(
            summary(
                date = firstDate,
                coverMillis = 3_000L,
                innerMillis = 1_000L,
                openedCount = 1,
            ),
            summary(
                date = firstDate.plusDays(58L),
                coverMillis = 1_000L,
                innerMillis = 3_000L,
                openedCount = 1,
            ),
        )
        val rangeEnd = firstDate.plusDays(59L)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        val result = analyzer.analyze(
            summaries = summaries,
            period = LongTermPeriod.DAYS_90,
            rangeEndMillis = rangeEnd,
            zoneId = zoneId,
        )

        assertNull(result.firstThirtyDayInnerRatio)
        assertNull(result.recentThirtyDayInnerRatio)
        assertNull(result.thirtyDayInnerRatioDelta)
    }

    @Test
    fun analyzesOnlyTheSelectedCustomDateRange() {
        val firstDate = LocalDate.of(2026, 1, 1)
        val summaries = (0L until 60L).map { offset ->
            summary(
                date = firstDate.plusDays(offset),
                coverMillis = 1_000L,
                innerMillis = 2_000L,
                openedCount = 1,
            )
        }
        val selectedStart = firstDate.plusDays(10L)
        val selectedEndExclusive = firstDate.plusDays(50L)

        val result = analyzer.analyzeRange(
            summaries = summaries,
            rangeStartMillis = selectedStart.atStartOfDay(zoneId).toInstant().toEpochMilli(),
            rangeEndMillis = selectedEndExclusive
                .atStartOfDay(zoneId)
                .toInstant()
                .toEpochMilli(),
            recordingEndMillis = firstDate.plusDays(60L)
                .atStartOfDay(zoneId)
                .toInstant()
                .toEpochMilli(),
            zoneId = zoneId,
        )

        assertEquals(40, result.calendarDayCount)
        assertEquals(40, result.observedDayCount)
        assertEquals(40_000L, result.coverMillis)
        assertEquals(80_000L, result.innerMillis)
        assertEquals(6, result.buckets.size)
    }

    @Test
    fun rejectsCustomRangeEndingAfterRecordedHistory() {
        val firstDate = LocalDate.of(2026, 1, 1)
        val rangeStart = firstDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val recordingEnd = firstDate.plusDays(1L)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()
        val rangeEnd = firstDate.plusDays(2L)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        val error = assertThrows(IllegalArgumentException::class.java) {
            analyzer.analyzeRange(
                summaries = emptyList(),
                rangeStartMillis = rangeStart,
                rangeEndMillis = rangeEnd,
                recordingEndMillis = recordingEnd,
                zoneId = zoneId,
            )
        }

        assertEquals("Analysis range must end within the recorded history", error.message)
    }

    @Test
    fun ignoresSummariesAfterRecordedHistoryInRecentComparison() {
        val firstDate = LocalDate.of(2026, 1, 1)
        val summaries = listOf(
            summary(
                date = firstDate,
                coverMillis = 3_000L,
                innerMillis = 1_000L,
                openedCount = 1,
            ),
            summary(
                date = firstDate.plusDays(59L),
                coverMillis = 1_000L,
                innerMillis = 3_000L,
                openedCount = 1,
            ),
            summary(
                date = firstDate.plusDays(60L),
                coverMillis = 4_000L,
                innerMillis = 0L,
                openedCount = 1,
            ),
        )
        val recordingEnd = firstDate.plusDays(60L)
            .atStartOfDay(zoneId)
            .toInstant()
            .toEpochMilli()

        val result = analyzer.analyzeRange(
            summaries = summaries,
            rangeStartMillis = firstDate.plusDays(10L)
                .atStartOfDay(zoneId)
                .toInstant()
                .toEpochMilli(),
            rangeEndMillis = firstDate.plusDays(20L)
                .atStartOfDay(zoneId)
                .toInstant()
                .toEpochMilli(),
            recordingEndMillis = recordingEnd,
            zoneId = zoneId,
        )

        assertEquals(0.25f, result.firstThirtyDayInnerRatio ?: 0f, 0f)
        assertEquals(0.75f, result.recentThirtyDayInnerRatio ?: 0f, 0f)
    }

    @Test
    fun reportsUnsuccessfulAttemptsAndLongestSuccessGap() {
        val attempts = listOf(
            attempt(0L, SyncAttemptStatus.SUCCESS),
            attempt(TimeUnit.HOURS.toMillis(6), SyncAttemptStatus.PERMISSION_DENIED),
            attempt(TimeUnit.HOURS.toMillis(18), SyncAttemptStatus.SUCCESS),
        )

        val result = analyzer.collectionHealth(attempts)

        assertEquals(3, result.recordedAttemptCount)
        assertEquals(1, result.unsuccessfulAttemptCount)
        assertEquals(TimeUnit.HOURS.toMillis(18), result.longestSuccessfulSyncGapMillis)
        assertEquals(0, result.collectionInterruptionCount)
    }

    @Test
    fun countsObservedInnerAndEvidenceGapDaysSeparately() {
        val firstDate = LocalDate.of(2026, 1, 1)
        fun day(index: Long, cover: Long = 0L, inner: Long = 0L, excluded: Long = 0L, gaps: Int = 0) =
            summary(firstDate.plusDays(index), cover, inner, excluded, 0, gaps)
        val summaries = listOf(
            day(0),
            day(1, cover = 1_000L),
            day(2, inner = 1_000L),
            day(3, excluded = 1_000L),
            day(4, gaps = 1),
            day(5).copy(openedCount = 1),
            day(6).copy(closedCount = 1),
        )

        val result = analyzer.analyze(
            summaries = summaries,
            period = LongTermPeriod.DAYS_7,
            rangeEndMillis = firstDate.plusDays(7).atStartOfDay(zoneId).toInstant().toEpochMilli(),
            zoneId = zoneId,
        )

        assertEquals(6, result.observedDayCount)
        assertEquals(1, result.innerUsedDayCount)
        assertEquals(2, result.evidenceGapDayCount)
        assertEquals(listOf(0, 1, 1, 1, 1, 1, 1), result.buckets.map { it.observedDayCount })
        assertEquals(listOf(0, 0, 0, 1, 1, 0, 0), result.buckets.map { it.evidenceGapDayCount })
        assertEquals(listOf(0L, 0L, 1_000L, 0L, 0L, 0L, 0L), result.buckets.map { it.innerMillis })
    }

    @Test
    fun keepsDailyBucketsForThirtyDaysAndEndsTheLastWeekOnTheLastDay() {
        val end = LocalDate.of(2026, 3, 1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        fun buckets(days: Long) = analyzer.analyzeRange(
            summaries = emptyList(),
            rangeStartMillis = end - TimeUnit.DAYS.toMillis(days),
            rangeEndMillis = end,
            recordingEndMillis = end,
            zoneId = zoneId,
        ).buckets

        assertEquals(30, buckets(30).size)
        assertEquals(5, buckets(31).size)
        // Five weeks and one day: the last day needs its own bucket.
        assertEquals(6, buckets(36).size)
        assertEquals(end, buckets(36).last().endMillis)
    }

    @Test
    fun calculatesRatiosAndAveragesAndTreatsMissingTimeAsZero() {
        val firstDate = LocalDate.of(2026, 1, 1)
        fun analyze(vararg summaries: DailyPostureSummary) = analyzer.analyze(
            summaries = summaries.toList(),
            period = LongTermPeriod.DAYS_7,
            rangeEndMillis = firstDate.plusDays(7).atStartOfDay(zoneId).toInstant().toEpochMilli(),
            zoneId = zoneId,
        )

        val used = analyze(
            summary(firstDate, 1_000L, 3_000L, 1_000L, openedCount = 2),
            summary(firstDate.plusDays(1), 2_000L, 2_000L, 1_000L, openedCount = 3),
        )
        assertEquals(0.625f, used.innerRatio, 0f)
        assertEquals(0.8f, used.dataCoverageRatio, 0f)
        assertEquals(2.5f, used.averageOpenedPerObservedDay, 0f)
        assertEquals(listOf(0.75f, 0.5f), used.buckets.take(2).map { it.innerRatio })

        val empty = analyze()
        assertEquals(0f, empty.innerRatio, 0f)
        assertEquals(0f, empty.dataCoverageRatio, 0f)
        assertEquals(0f, empty.averageOpenedPerObservedDay, 0f)
        assertEquals(0f, empty.buckets.first().innerRatio, 0f)
    }

    @Test
    fun longestGapIsTheTimeBetweenSuccessesAndNotTheLastSuccessTime() {
        val attempts = listOf(10L, 12L, 15L).map {
            attempt(TimeUnit.HOURS.toMillis(it), SyncAttemptStatus.SUCCESS)
        }

        assertEquals(
            TimeUnit.HOURS.toMillis(3),
            analyzer.collectionHealth(attempts).longestSuccessfulSyncGapMillis,
        )
    }

    private fun summary(
        date: LocalDate,
        coverMillis: Long,
        innerMillis: Long,
        excludedMillis: Long = 0L,
        openedCount: Int,
        evidenceGapCount: Int = 0,
    ): DailyPostureSummary {
        val start = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        return DailyPostureSummary(
            dayStartMillis = start,
            dayEndMillis = end,
            zoneId = zoneId.id,
            coverMillis = coverMillis,
            innerMillis = innerMillis,
            excludedMillis = excludedMillis,
            openedCount = openedCount,
            closedCount = openedCount,
            evidenceGapCount = evidenceGapCount,
        )
    }

    private fun attempt(time: Long, status: SyncAttemptStatus) = SyncAttempt(
        attemptedAtMillis = time,
        queryBeginMillis = 0L,
        queryEndMillis = time,
        status = status,
        readEventCount = 0,
    )
}
