package com.nagopy.android.foldlytics

import com.nagopy.android.foldlytics.model.AnalysisPeriod
import com.nagopy.android.foldlytics.model.Calibration
import com.nagopy.android.foldlytics.model.CalibrationValidationFailure
import com.nagopy.android.foldlytics.model.DisplayConfiguration
import com.nagopy.android.foldlytics.model.DisplayPosture
import com.nagopy.android.foldlytics.model.PeriodUsageSummary
import com.nagopy.android.foldlytics.model.PostureEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MainUiStateTest {
    private val coverConfiguration = DisplayConfiguration(
        screenWidthDp = 360,
        screenHeightDp = 800,
        smallestScreenWidthDp = 360,
        orientation = 1,
        densityDpi = 420,
    )
    private val innerConfiguration = DisplayConfiguration(
        screenWidthDp = 720,
        screenHeightDp = 830,
        smallestScreenWidthDp = 720,
        orientation = 1,
        densityDpi = 420,
    )
    private val calibration = Calibration(
        cover = coverConfiguration,
        inner = innerConfiguration,
    )
    private val calibratedState = MainUiState(calibration = calibration)

    @Test
    fun classifiesTheLiveConfigurationOutsideMultiWindowMode() {
        val state = calibratedState.withConfiguration(
            configuration = innerConfiguration,
            isInMultiWindowMode = false,
        )

        assertTrue(state.currentConfigurationCanBePostureEvidence)
        assertEquals(DisplayPosture.INNER, state.currentPosture)
    }

    @Test
    fun reportsUnknownForAMultiWindowConfiguration() {
        val state = calibratedState.withConfiguration(
            configuration = innerConfiguration,
            isInMultiWindowMode = true,
        )

        assertFalse(state.currentConfigurationCanBePostureEvidence)
        assertEquals(DisplayPosture.UNKNOWN, state.currentPosture)
    }

    @Test
    fun keepsTheMultiWindowConfigurationVisibleForDiagnostics() {
        val state = calibratedState.withConfiguration(
            configuration = innerConfiguration,
            isInMultiWindowMode = true,
        )

        assertEquals(innerConfiguration, state.currentConfiguration)
    }

    @Test
    fun reloadingCalibrationDoesNotClassifyAMultiWindowConfiguration() {
        val state = calibratedState
            .withConfiguration(configuration = coverConfiguration, isInMultiWindowMode = true)
            .withCalibration(calibration)

        assertEquals(DisplayPosture.UNKNOWN, state.currentPosture)
    }

    @Test
    fun clearingCalibrationDoesNotClassifyAMultiWindowConfiguration() {
        val state = calibratedState
            .withConfiguration(configuration = innerConfiguration, isInMultiWindowMode = true)
            .withCalibration(Calibration())

        assertEquals(DisplayPosture.UNKNOWN, state.currentPosture)
    }

    @Test
    fun leavingMultiWindowModeClassifiesTheLiveConfigurationAgain() {
        val state = calibratedState
            .withConfiguration(configuration = coverConfiguration, isInMultiWindowMode = true)
            .withConfiguration(configuration = coverConfiguration, isInMultiWindowMode = false)

        assertEquals(DisplayPosture.COVER, state.currentPosture)
    }

    @Test
    fun reportsUnknownForAnUnusableConfiguration() {
        val state = calibratedState.withConfiguration(
            configuration = coverConfiguration.copy(screenWidthDp = 0, screenHeightDp = 0),
            isInMultiWindowMode = false,
        )

        assertFalse(state.currentConfigurationCanBePostureEvidence)
        assertEquals(DisplayPosture.UNKNOWN, state.currentPosture)
    }

    @Test
    fun savingCalibrationClassifiesTheLiveConfiguration() {
        val state = MainUiState()
            .withConfiguration(configuration = innerConfiguration, isInMultiWindowMode = false)
            .withCalibration(calibration)

        assertEquals(DisplayPosture.INNER, state.currentPosture)
    }

    @Test
    fun retainsTheSuccessfulSnapshotPeriodWhileAnotherPeriodIsRequested() {
        val state = MainUiState(
            selectedPeriod = AnalysisPeriod.HOURS_1,
            analyzedPeriod = AnalysisPeriod.HOURS_24,
            isAnalysisLoading = true,
        )

        assertEquals(AnalysisPeriod.HOURS_24, state.displayedAnalysisPeriod)
    }

    @Test
    fun preparesTheFirstResultsUntilTheyAreShown() {
        val state = MainUiState()

        assertFalse(state.isPreparingFirstResults)
        assertTrue(state.copy(isLoading = true).isPreparingFirstResults)
        assertTrue(state.copy(isAnalysisLoading = true).isPreparingFirstResults)
        assertFalse(
            state.copy(isLoading = true, isAnalysisLoading = true, periodSummary = summary)
                .isPreparingFirstResults,
        )
    }

    @Test
    fun summaryRatiosUseTheClassifiedAndObservedTime() {
        val used = summary.copy(coverMillis = 1_000L, innerMillis = 3_000L, excludedMillis = 1_000L)
        assertEquals(0.75f, used.innerRatio, 0f)
        assertEquals(0.8f, used.dataCoverageRatio, 0f)

        val empty = summary.copy(coverMillis = 0L)
        assertEquals(0f, empty.innerRatio, 0f)
        assertEquals(0f, empty.dataCoverageRatio, 0f)
    }

    @Test
    fun diagnosticHistoryFlagsFollowItsStatus() {
        fun state(status: DiagnosticHistoryStatus, refreshing: Boolean = false) = MainUiState(
            diagnosticHistory = DiagnosticHistoryState(
                status = status,
                refreshingEvents = emptyList<PostureEvent>().takeIf { refreshing },
            ),
        )
        val pending = setOf(DiagnosticHistoryStatus.PENDING, DiagnosticHistoryStatus.LOADING)

        DiagnosticHistoryStatus.entries.forEach { status ->
            assertEquals("$status", status in pending, state(status).isDiagnosticHistoryPending)
            assertFalse("$status", state(status).isDiagnosticHistoryRefreshing)
            assertEquals(
                "$status",
                status in pending,
                state(status, refreshing = true).isDiagnosticHistoryRefreshing,
            )
            assertEquals(
                "$status",
                status == DiagnosticHistoryStatus.FAILED,
                state(status).isDiagnosticHistoryFailed,
            )
        }
    }

    @Test
    fun calibrationFailureIsShownAndClearedWithTheCalibration() {
        val tooClose = Calibration(cover = coverConfiguration, inner = coverConfiguration)

        val failed = MainUiState().withCalibration(tooClose)
        assertEquals(tooClose, failed.calibration)
        assertEquals(
            CalibrationValidationFailure.ANCHORS_TOO_CLOSE,
            failed.calibrationValidationFailure,
        )
        assertNull(failed.withCalibration(calibration).calibrationValidationFailure)
        assertEquals(
            CalibrationValidationFailure.ANCHORS_TOO_CLOSE,
            MainUiState(calibration = tooClose)
                .withConfiguration(coverConfiguration, isInMultiWindowMode = false)
                .calibrationValidationFailure,
        )
    }

    private val summary = PeriodUsageSummary(
        period = AnalysisPeriod.HOURS_24,
        rangeStartMillis = 0L,
        rangeEndMillis = 1L,
        coverMillis = 1L,
        innerMillis = 0L,
        excludedMillis = 0L,
        openedCount = 0,
        closedCount = 0,
        apps = emptyList(),
    )
}
