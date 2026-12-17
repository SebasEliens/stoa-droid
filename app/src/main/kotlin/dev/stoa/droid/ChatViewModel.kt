package dev.stoa.droid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.stoa.rag.Answer
import dev.stoa.rag.AnswerPipeline
import dev.stoa.rag.Block
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class Turn(
    val question: String,
    val answer: Answer? = null,
)

/** The settings knobs are mocked (D004-3): held here so the screens respond, read by nothing else. */
data class MockSettings(
    val model: Int = 0,
    val wifiOnly: Boolean = true,
    val tone: Int = 1,
    val passages: Int = 3,
    val verbatim: Boolean = true,
    val blockNetwork: Boolean = true,
)

class ChatViewModel(
    private val pipeline: () -> AnswerPipeline,
    findModel: () -> String? = { null },
) : ViewModel() {
    private val _persona = MutableStateFlow(Persona.ALL)
    private val _turns = MutableStateFlow<List<Turn>>(emptyList())
    private val _busy = MutableStateFlow(false)
    private var job: Job? = null
    val persona: StateFlow<Persona> = _persona
    val turns: StateFlow<List<Turn>> = _turns
    val busy: StateFlow<Boolean> = _busy

    /** Shown in setup and settings; the pipeline does not read them yet (D004-3). */
    val settings = MutableStateFlow(MockSettings())

    /** The installed model's file name, or null in demo mode; found by listing a directory, so off the main thread. */
    val modelName = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch(Dispatchers.IO) { modelName.value = findModel() }
    }

    /** Exactly one persona answers (D004-2). */
    fun pick(p: Persona) {
        _persona.value = p
    }

    /** Deletes every turn, stopping an answer that is still streaming. */
    fun clear() {
        job?.cancel()
        _turns.value = emptyList()
        _busy.value = false
    }

    fun ask(question: String) {
        if (question.isBlank() || _busy.value) return
        _busy.value = true
        _turns.update { it + Turn(question) }
        val authors = _persona.value.authors
        job =
            viewModelScope.launch(Dispatchers.Default) {
                try {
                    pipeline().ask(question, authors).collect { answer ->
                        _turns.update { it.dropLast(1) + Turn(question, answer) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (
                    @Suppress("TooGenericExceptionCaught") e: Exception,
                ) {
                    val error =
                        Answer(
                            listOf(Block.Prose("Something went wrong: ${e.message ?: e::class.simpleName}")),
                            emptyList(),
                            0,
                            0,
                        )
                    _turns.update { it.dropLast(1) + Turn(question, error) }
                } finally {
                    _busy.value = false
                }
            }
    }
}
