package dev.stoa.droid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.stoa.droid.ui.ChatScreen
import dev.stoa.droid.ui.LibraryScreen
import dev.stoa.droid.ui.PickerScreen
import dev.stoa.droid.ui.ReaderScreen
import dev.stoa.droid.ui.SettingsScreen
import dev.stoa.droid.ui.SetupScreen
import dev.stoa.droid.ui.StoaIcons
import dev.stoa.droid.ui.StoaTheme
import dev.stoa.droid.ui.WelcomeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as StoaApp).container
        setContent { StoaTheme { StoaRoot(container) } }
    }
}

private enum class Tab(
    val label: String,
    val icon: ImageVector,
    val screen: Screen,
) {
    CHAT("Chat", StoaIcons.Chat, Screen.Chat),
    LIBRARY("Library", StoaIcons.Book, Screen.Library),
    SETTINGS("Settings", StoaIcons.Settings, Screen.Settings),
}

@Composable
private fun StoaRoot(container: AppContainer) {
    val nav = viewModel { NavViewModel(container) }
    val chat = viewModel { ChatViewModel({ container.pipeline }, { container.modelName }) }
    val library = viewModel { LibraryViewModel({ container.corpus }, { container.retriever }) }
    val stack by nav.stack.collectAsState()
    val screen = stack.lastOrNull()
    BackHandler(enabled = stack.size > 1) { nav.back() }
    val tab = Tab.entries.firstOrNull { it.screen == screen }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        bottomBar = { if (tab != null) TabBar(tab) { nav.tab(it.screen) } },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .imePadding(),
        ) {
            if (screen != null) Screens(screen, nav, chat, library)
        }
    }
}

@Composable
private fun TabBar(
    current: Tab,
    onSelect: (Tab) -> Unit,
) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
        Tab.entries.forEach { t ->
            NavigationBarItem(
                selected = t == current,
                onClick = { onSelect(t) },
                icon = { Icon(t.icon, null) },
                label = { Text(t.label) },
            )
        }
    }
}

@Composable
private fun Screens(
    screen: Screen,
    nav: NavViewModel,
    chat: ChatViewModel,
    library: LibraryViewModel,
) {
    val settings by chat.settings.collectAsState()
    val modelName by chat.modelName.collectAsState()
    val works by library.works.collectAsState()
    when (screen) {
        Screen.Welcome -> WelcomeScreen(onStart = { nav.push(Screen.Setup) })
        Screen.Setup ->
            SetupScreen(
                settings = settings,
                passageCount = works.sumOf { it.passages.size },
                onSettings = { chat.settings.value = it },
                onBack = nav::back,
                onDone = nav::finishSetup,
            )
        Screen.Chat -> Chat(chat, modelName, nav)
        Screen.Picker -> {
            val persona by chat.persona.collectAsState()
            PickerScreen(
                current = persona,
                counts = works.flatMap { it.passages }.groupingBy { it.philosopher }.eachCount(),
                onPick = {
                    chat.pick(it)
                    nav.back()
                },
                onBack = nav::back,
            )
        }
        Screen.Library -> Library(library, nav)
        is Screen.Reader ->
            works.firstOrNull { it.title == screen.work }?.let {
                ReaderScreen(
                    it,
                    screen.passageId,
                    nav::back,
                )
            }
        Screen.Settings ->
            SettingsScreen(
                settings = settings,
                modelName = modelName,
                onSettings = { chat.settings.value = it },
                onDeleteChats = chat::clear,
                onReplayWelcome = nav::replayWelcome,
            )
    }
}

@Composable
private fun Chat(
    chat: ChatViewModel,
    modelName: String?,
    nav: NavViewModel,
) {
    val persona by chat.persona.collectAsState()
    val turns by chat.turns.collectAsState()
    val busy by chat.busy.collectAsState()
    ChatScreen(
        persona = persona,
        turns = turns,
        busy = busy,
        modelLabel = modelName?.substringBeforeLast('.') ?: "Demo answers",
        onAsk = chat::ask,
        onPick = { nav.push(Screen.Picker) },
        onNewChat = chat::clear,
        onReadInContext = { nav.push(Screen.Reader(it.work, it.id)) },
    )
}

@Composable
private fun Library(
    library: LibraryViewModel,
    nav: NavViewModel,
) {
    val works by library.works.collectAsState()
    val author by library.author.collectAsState()
    val query by library.query.collectAsState()
    val results by library.results.collectAsState()
    LibraryScreen(
        works = works,
        author = author,
        query = query,
        results = results,
        onFilter = library::filter,
        onSearch = library::search,
        onOpen = { w, p -> nav.push(Screen.Reader(w.title, p?.id)) },
    )
}
