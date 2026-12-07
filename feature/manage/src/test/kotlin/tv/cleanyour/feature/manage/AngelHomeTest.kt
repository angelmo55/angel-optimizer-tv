package tv.cleanyour.feature.manage

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import tv.cleanyour.core.flows.ChipState
import tv.cleanyour.core.flows.ManageIntent
import tv.cleanyour.core.flows.ManageState
import tv.cleanyour.core.flows.TvCard
import tv.cleanyour.core.model.DebugState
import tv.cleanyour.core.model.Level
import tv.cleanyour.core.model.TvId
import tv.cleanyour.ui.design.theme.CytTheme

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rUS-w360dp-h720dp-hdpi")
class AngelHomeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun firstRunShowsAngelWithOneConnectActionAndNoProfiles() {
        var intent: ManageIntent? = null
        compose.setContent {
            CytTheme(darkTheme = true, reducedMotion = true) {
                ManageScreen(ManageState(loading = false), { intent = it }, onDiagnostics = {})
            }
        }
        compose.onNodeWithText("Angel Optimizer TV").assertIsDisplayed()
        compose.onNodeWithText("Angel dashboard").assertDoesNotExist()
        compose.onNodeWithText("TV cleanup and home").assertDoesNotExist()
        compose.onNodeWithText("Connect TV").performClick()
        compose.runOnIdle { assertEquals(ManageIntent.SetUpAnother, intent) }
    }

    @Test fun cleanupAndAngelToolsUseTheSelectedTvOnOneHome() {
        val id = TvId("0123456789abcdef")
        val tv = TvCard(id, "Living Room TV", null, false, 0, Level.SIMPLE,
            ChipState.CONNECTED, null, 0, emptyList(), null, DebugState.ON)
        val taps = mutableListOf<Any>()
        compose.setContent {
            CytTheme(darkTheme = true, reducedMotion = true) {
                ManageScreen(ManageState(cards = listOf(tv), selected = id, loading = false),
                    { taps.add(it) }, onDiagnostics = { taps.add(it) },
                    onDeviceTool = { tvId, kind -> taps.add(tvId to kind) })
            }
        }
        compose.onNodeWithText("Review TV cleanup").performScrollTo().performClick()
        compose.onNodeWithText("Diagnostics").performScrollTo().performClick()
        compose.onNodeWithText("App tools").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf(ManageIntent.CleanAgain, id, id to "apps"), taps)
        }
    }
}
