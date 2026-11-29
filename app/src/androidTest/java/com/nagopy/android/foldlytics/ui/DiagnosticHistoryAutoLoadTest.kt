package com.nagopy.android.foldlytics.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.nagopy.android.foldlytics.DiagnosticHistoryState
import com.nagopy.android.foldlytics.DiagnosticHistoryStatus
import com.nagopy.android.foldlytics.MainUiState
import com.nagopy.android.foldlytics.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Diagnostics loads a new pending history by itself, but a failed one only on Retry. */
class DiagnosticHistoryAutoLoadTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun failedGenerationDoesNotAutoloadUntilRetry() {
        val resources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        var loads = 0
        var history by mutableStateOf(DiagnosticHistoryState(generation = 1L, status = DiagnosticHistoryStatus.PENDING))
        composeRule.setContent {
            FoldlyticsTheme {
                Surface {
                    Box(Modifier.size(360.dp, 720.dp)) {
                        DiagnosticsContent(
                            state = MainUiState(hasUsageAccess = true, diagnosticHistory = history),
                            scaffoldPadding = PaddingValues(0.dp),
                            onLoadDiagnosticHistory = { loads += 1 },
                        )
                    }
                }
            }
        }
        composeRule.waitForIdle()
        assertEquals(1, loads)

        // A stale reload failed: the new generation is FAILED, and must not load by itself.
        history = DiagnosticHistoryState(generation = 2L, status = DiagnosticHistoryStatus.FAILED)
        composeRule.waitForIdle()
        assertEquals(1, loads)

        val retry = resources.getString(R.string.action_retry)
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(retry))
        composeRule.onNodeWithText(retry).performClick()
        composeRule.waitForIdle()
        assertEquals(2, loads)

        // The retried load publishes LOADING in the same generation; that does not load again.
        history = history.copy(status = DiagnosticHistoryStatus.LOADING)
        composeRule.waitForIdle()
        assertEquals(2, loads)

        // A later analysis starts a pending generation, which loads by itself again.
        history = DiagnosticHistoryState(generation = 3L, status = DiagnosticHistoryStatus.PENDING)
        composeRule.waitForIdle()
        assertEquals(3, loads)
    }
}
