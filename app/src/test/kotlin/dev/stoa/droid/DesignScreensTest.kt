package dev.stoa.droid

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

fun isPersona() = hasTestTag("persona")

/** The screens from docs/mockups/stoa-ui-mocks.html, driven on the JVM with no model (demo mode). */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = FAIRPHONE)
class DesignScreensTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun `S004-1 a fresh install walks from welcome through setup to the chat`() {
        launchApp(setupDone = false)
        compose.awaitText("Runs on this phone. Nothing leaves it.")
        compose.tap("Get started")
        compose.awaitText("Set up the stoa")
        compose.tap("Download and set up")
        compose.awaitText("Start talking")
        compose.tap("Start talking")
        compose.awaitText("Ask the Stoics")
    }

    @Test
    fun `S004-2 once setup is done the app opens on the chat`() {
        launchApp(setupDone = true)
        compose.awaitText("Ask the Stoics")
        compose.onNodeWithText("Get started").assertDoesNotExist()
    }

    @Test
    fun `S004-3 picking Seneca makes him answer, alone`() {
        launchApp()
        compose.awaitText("The whole stoa")
        compose.tap("The whole stoa")
        compose.tap("Seneca")
        compose.awaitText("Ask Seneca")
        compose.ask("How should I deal with anger and insults?")
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("source")).fetchSemanticsNodes().isNotEmpty() }
        val refs =
            compose.onAllNodes(hasTestTag("source")).fetchSemanticsNodes().map {
                it.config[SemanticsProperties.Text].joinToString()
            }
        assertTrue(refs.joinToString(), refs.all { "Letter" in it })
    }

    @Test
    fun `S004-4 a source chip opens the passage verbatim, then the reader`() {
        launchApp()
        compose.ask("Someone insulted me. How should I respond?")
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("source")).fetchSemanticsNodes().isNotEmpty() }
        // Rank 2 is Letter 7.5, a long passage: the buttons must stay on screen below it.
        compose.onAllNodes(hasTestTag("source"))[1].performClick()
        compose.awaitText("Rank 2 of")
        compose.onNodeWithTag("sheet-passage").assertExists()
        compose.onNodeWithText("Read in context").assertIsDisplayed().performClick()
        compose.waitUntil(10_000) { compose.onAllNodes(hasTestTag("reader")).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `S004-5 the library filters by author and searches a word`() {
        launchApp()
        compose.awaitText("Library")
        compose.tap("Library")
        compose.awaitText("Moral Letters to Lucilius")
        compose.onNode(hasText("Seneca") and hasTestTag("filter")).performClick()
        compose.awaitText("Moral Letters to Lucilius")
        compose.onNodeWithText("Meditations").assertDoesNotExist()
        compose.onNode(hasTestTag("search")).performTextInput("zzzzqx")
        compose.awaitText("Nothing matched")
        compose.onNodeWithTag("search").performTextReplacement("fortune")
        compose.awaitText("Letter")
    }

    @Test
    fun `S004-6 deleting all conversations empties the chat`() {
        launchApp()
        compose.ask("smarth phones")
        compose.awaitText("None of the passages")
        compose.tap("Settings")
        compose.tap("Delete all conversations")
        compose.tap("Delete")
        compose.tap("Chat")
        compose.awaitText("Ask the Stoics")
        compose.onNodeWithText("None of the passages", substring = true).assertDoesNotExist()
    }

    @Test
    fun `S004-7 tabs switch screens and back returns towards the chat`() {
        val app = launchApp()
        compose.awaitText("Chat")
        compose.tap("Settings")
        compose.awaitText("Passages per answer")
        app.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.awaitText("Ask the Stoics")
        compose.tap("The whole stoa")
        compose.awaitText("Who will you ask?")
        app.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.awaitText("Ask the Stoics")
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
    }
}
