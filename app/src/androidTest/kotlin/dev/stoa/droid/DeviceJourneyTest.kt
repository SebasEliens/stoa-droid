package dev.stoa.droid

import android.content.Context
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.core.content.edit
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import dev.stoa.data.Corpus
import dev.stoa.data.Passage
import dev.stoa.droid.ui.QUOTE_CITE
import dev.stoa.droid.ui.QUOTE_TEXT
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The real app on the phone with a fake model ([FakeLlmRunner]): ask, wait for the streamed answer to finish,
 * check every quote card against the corpus, rotate. Run by scripts/device-check.sh.
 */
@RunWith(AndroidJUnit4::class)
class DeviceJourneyTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val corpus =
        instrumentation.targetContext.assets
            .open("passages.jsonl")
            .use(Corpus::load)

    private val prefs =
        instrumentation.targetContext.getSharedPreferences(AppContainer.PREFS, Context.MODE_PRIVATE)
    private val setupDoneBefore = prefs.getBoolean(AppContainer.SETUP_DONE, false)
    private lateinit var app: ActivityScenario<MainActivity>

    /** Opens the chat directly; the phone's own "setup finished" flag is put back afterwards. */
    @Before
    fun openChat() {
        prefs.edit { putBoolean(AppContainer.SETUP_DONE, true) }
        app = ActivityScenario.launch(MainActivity::class.java)
    }

    @After
    fun restore() {
        app.close()
        device.setOrientationNatural()
        device.unfreezeRotation()
        prefs.edit(commit = true) { putBoolean(AppContainer.SETUP_DONE, setupDoneBefore) }
    }

    @Test
    fun `S001-1 on device a matching question streams to a quote card with philosopher ref and translator`() {
        askAndAwaitAnswer(QUESTION)
        compose.onNodeWithText("Epictetus, Enchiridion 20", substring = true).assertExists()
        compose.onNodeWithText(FakeLlmApp.INTRO).assertExists()
        assertNoError()
    }

    @Test
    fun `S001-3 on device every quote card shown is a verbatim slice of its passage`() {
        askAndAwaitAnswer(QUESTION)
        assertQuoteCardsVerbatim()
    }

    @Test
    fun `D001-5 on device rotation keeps the chat`() {
        askAndAwaitAnswer(QUESTION)
        val cards = assertQuoteCardsVerbatim()

        device.setOrientationLeft()
        device.waitForIdle()
        compose.waitForIdle()

        assertFalse("the phone did not rotate", device.isNaturalOrientation)
        compose.onNodeWithText(QUESTION).assertExists()
        assertEquals("quote cards changed on rotation", cards, assertQuoteCardsVerbatim())
        assertNoError()
    }

    private fun askAndAwaitAnswer(question: String) {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        val input = compose.onNode(hasSetTextAction())
        input.performTextInput(question)
        compose.onNode(hasContentDescription("Send")).performClick()
        // Send is enabled only with a draft and no answer streaming: type one, wait, clear it.
        input.performTextInput("draft")
        compose.waitUntil(TIMEOUT_MS) {
            compose.onAllNodes(hasContentDescription("Send") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        input.performTextClearance()
    }

    /** Checks every quote card against the corpus passage its source line names; returns (label, quote) pairs. */
    private fun assertQuoteCardsVerbatim(): List<Pair<String, String>> {
        val quotes = compose.onAllNodesWithTag(QUOTE_TEXT, useUnmergedTree = true).fetchSemanticsNodes()
        val labels = compose.onAllNodesWithTag(QUOTE_CITE, useUnmergedTree = true).fetchSemanticsNodes()
        assertTrue("no quote card shown", quotes.isNotEmpty())
        assertEquals("every quote card has a source line", quotes.size, labels.size)
        return quotes.zip(labels).map { (q, l) ->
            val quote = q.text()
            val label = l.text()
            val passage = corpus.passages.singleOrNull { it.label() == label }
            assertNotNull("label '$label' names no passage in the corpus", passage)
            assertTrue("quote is not verbatim in ${passage!!.id}: $quote", quote in passage.text)
            label to quote
        }
    }

    private fun assertNoError() =
        compose.onAllNodesWithText("Something went wrong", substring = true).fetchSemanticsNodes().let {
            assertTrue("error shown", it.isEmpty())
        }

    private fun Passage.label() = "${philosopher.displayName}, $ref · tr. $translator"

    private companion object {
        const val QUESTION = "Someone insulted me. How should I respond?"
        const val TIMEOUT_MS = 10_000L
    }
}

private fun SemanticsNode.text() =
    config.getOrElse(SemanticsProperties.Text) { emptyList() }.joinToString("") { it.text }
