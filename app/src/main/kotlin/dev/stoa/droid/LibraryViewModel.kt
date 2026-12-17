package dev.stoa.droid

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.stoa.data.Corpus
import dev.stoa.data.Passage
import dev.stoa.data.Philosopher
import dev.stoa.rag.Retriever
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class Work(
    val title: String,
    val philosopher: Philosopher,
    val translator: String,
    val passages: List<Passage>,
)

/** The corpus as a library: works, author filter and keyword search, all computed off the main thread. */
class LibraryViewModel(
    private val corpus: () -> Corpus,
    private val retriever: () -> Retriever,
) : ViewModel() {
    private val _works = MutableStateFlow<List<Work>>(emptyList())
    private val _author = MutableStateFlow<Philosopher?>(null)
    private val _query = MutableStateFlow("")
    private val _results = MutableStateFlow<List<Passage>>(emptyList())
    private var search: Job? = null
    val works: StateFlow<List<Work>> = _works
    val author: StateFlow<Philosopher?> = _author
    val query: StateFlow<String> = _query
    val results: StateFlow<List<Passage>> = _results

    init {
        viewModelScope.launch(Dispatchers.Default) {
            _works.value =
                corpus()
                    .passages
                    .groupBy { it.work }
                    .map { (title, ps) -> Work(title, ps.first().philosopher, ps.first().translator, ps) }
        }
    }

    fun filter(p: Philosopher?) {
        _author.value = p
        runSearch()
    }

    fun search(q: String) {
        _query.value = q
        runSearch()
    }

    private fun runSearch() {
        search?.cancel()
        val q = _query.value
        val authors = _author.value?.let { setOf(it) } ?: Philosopher.entries.toSet()
        search =
            viewModelScope.launch(Dispatchers.Default) {
                val found = if (q.isBlank()) emptyList() else retriever().search(q, authors, SEARCH_RESULTS)
                // Search does not suspend, so a superseded one still finishes: drop its stale results.
                ensureActive()
                _results.value = found
            }
    }

    private companion object {
        const val SEARCH_RESULTS = 20
    }
}
