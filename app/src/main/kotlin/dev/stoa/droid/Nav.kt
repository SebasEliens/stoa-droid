package dev.stoa.droid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Welcome : Screen

    data object Setup : Screen

    data object Chat : Screen

    data object Library : Screen

    data object Settings : Screen

    data object Picker : Screen

    data class Reader(
        val work: String,
        val passageId: String? = null,
    ) : Screen
}

/** The back stack (D004-1). Empty until the setup flag is read, off the main thread. */
class NavViewModel(
    private val container: AppContainer,
) : ViewModel() {
    private val _stack = MutableStateFlow<List<Screen>>(emptyList())
    val stack: StateFlow<List<Screen>> = _stack

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val start = if (container.setupDone) Screen.Chat else Screen.Welcome
            _stack.update { it.ifEmpty { listOf(start) } }
        }
    }

    fun push(screen: Screen) = _stack.update { it + screen }

    fun back() = _stack.update { if (it.size > 1) it.dropLast(1) else it }

    /** Chat is the root tab; every other tab sits one step above it, so back returns to the chat. */
    fun tab(screen: Screen) =
        _stack.update {
            if (screen ==
                Screen.Chat
            ) {
                listOf(Screen.Chat)
            } else {
                listOf(Screen.Chat, screen)
            }
        }

    fun finishSetup() = setSetupDone(true, listOf(Screen.Chat))

    fun replayWelcome() = setSetupDone(false, listOf(Screen.Welcome))

    private fun setSetupDone(
        done: Boolean,
        stack: List<Screen>,
    ) {
        _stack.value = stack
        viewModelScope.launch(Dispatchers.IO) { container.setupDone = done }
    }
}
