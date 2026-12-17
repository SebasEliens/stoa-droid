package dev.stoa.droid

import android.content.Context
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider

/** Fairphone (Gen. 6) in portrait, so screens lay out as on the phone. */
const val FAIRPHONE = "w412dp-h915dp-xxhdpi"

/** Starts the real app, with setup already finished unless [setupDone] is false. */
fun launchApp(setupDone: Boolean = true): ActivityScenario<MainActivity> {
    ApplicationProvider
        .getApplicationContext<Context>()
        .getSharedPreferences(AppContainer.PREFS, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(AppContainer.SETUP_DONE, setupDone)
        .commit()
    return ActivityScenario.launch(MainActivity::class.java)
}

fun ComposeTestRule.awaitText(text: String) =
    waitUntil(10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

fun ComposeTestRule.ask(question: String) {
    awaitText("Chat")
    onNode(hasSetTextAction()).performTextInput(question)
    onNode(hasContentDescription("Send")).performClick()
}

/** Clicks the node with exactly [text], scrolling it into view first when it sits in a scrollable column. */
fun SemanticsNodeInteractionsProvider.tap(text: String) {
    val node = onNodeWithText(text)
    runCatching { node.performScrollTo() }
    node.performClick()
}
