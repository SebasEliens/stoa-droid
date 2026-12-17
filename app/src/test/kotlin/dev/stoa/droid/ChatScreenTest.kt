package dev.stoa.droid

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The real app (MainActivity, AppContainer, assets) on the JVM, with no model installed: demo mode. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = FAIRPHONE)
class ChatScreenTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private fun assertNoError() = compose.onNodeWithText("Something went wrong", substring = true).assertDoesNotExist()

    @Test
    fun `S001-1 a matching question shows a verified quote card`() {
        launchApp()
        compose.ask("Someone insulted me. How should I respond?")
        compose.awaitText("Epictetus, Enchiridion 20")
        assertNoError()
    }

    @Test
    fun `S001-2 a question no passage matches gets a plain reply, not an error`() {
        launchApp()
        compose.ask("smarth phones")
        compose.awaitText("None of the passages")
        assertNoError()
    }

    @Test
    fun `S001-5 exactly one persona is chosen in the picker`() {
        launchApp()
        compose.awaitText("The whole stoa")
        compose.tap("The whole stoa")
        compose.tap("Epictetus")
        compose.awaitText("Ask Epictetus")
        compose.tap("Epictetus")
        compose.awaitText("Who will you ask?")
        compose.onNode(hasText("Epictetus") and isPersona()).assertIsSelected()
        listOf("Marcus Aurelius", "Seneca", "The whole stoa").forEach {
            compose.onNode(hasText(it) and isPersona()).assertIsNotSelected()
        }
    }
}
