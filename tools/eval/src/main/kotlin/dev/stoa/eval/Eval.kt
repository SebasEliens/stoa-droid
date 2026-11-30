package dev.stoa.eval

import com.google.ai.edge.litertlm.Backend
import dev.stoa.data.Corpus
import dev.stoa.data.Philosopher
import dev.stoa.llm.LiteRtLlm
import dev.stoa.rag.AnswerPipeline
import dev.stoa.rag.Block
import dev.stoa.rag.Retriever
import dev.stoa.rag.scriptedLlm
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import kotlin.system.exitProcess

@Serializable
data class Case(
    val q: String,
    val expect: List<String>,
    val authors: Set<Philosopher> = Philosopher.entries.toSet(),
)

@Serializable
data class Report(
    val mode: String,
    val cases: Int,
    val retrievalHitAt8: Double,
    val citationAccuracy: Double,
    val quoteCoverage: Double,
    val exactQuoteRate: Double,
)

const val MIN_HIT_AT_8 = 0.8
const val MIN_CITATION_ACCURACY = 0.9

/** "Letter 1." matches every passage of letter 1; anything else must match the ref exactly. */
fun matches(
    ref: String,
    expected: String,
) = if (expected.endsWith(".")) ref.startsWith(expected) else ref == expected

private class Tally {
    var hits = 0
    var answered = 0
    var shown = 0
    var correct = 0
    var tried = 0
    var dropped = 0

    fun report(
        mode: String,
        cases: Int,
    ) = Report(
        mode = mode,
        cases = cases,
        retrievalHitAt8 = ratio(hits, cases),
        citationAccuracy = ratio(correct, shown),
        quoteCoverage = ratio(answered, cases),
        exactQuoteRate = ratio(tried - dropped, tried),
    )

    private fun ratio(
        a: Int,
        b: Int,
    ) = if (b == 0) 0.0 else a.toDouble() / b
}

private suspend fun Tally.run(
    case: Case,
    retriever: Retriever,
    pipeline: AnswerPipeline,
) {
    val hit = retriever.search(case.q, case.authors, 8).any { p -> case.expect.any { matches(p.ref, it) } }
    val answer = pipeline.ask(case.q, case.authors).last()
    val quotes = answer.blocks.filterIsInstance<Block.Quote>()
    check(quotes.all { it.passage.text.contains(it.text) }) { "displayed a non-verbatim quote: ${case.q}" }
    val good = quotes.count { q -> case.expect.any { matches(q.passage.ref, it) } }
    if (hit) hits++
    if (quotes.isNotEmpty()) answered++
    shown += quotes.size
    correct += good
    tried += answer.quotesTried
    dropped += answer.quotesDropped
    val cited = quotes.joinToString { it.passage.ref }.ifEmpty { "-" }
    println("${if (hit) "hit " else "MISS"} $good/${quotes.size} cited [$cited]  ${case.q}")
}

fun main(args: Array<String>): Unit =
    runBlocking {
        val modelPath = args.indexOf("--real").takeIf { it >= 0 }?.let { args[it + 1] }
        val corpus = Corpus.load(File("corpus/passages.jsonl").inputStream())
        val cases =
            File("eval/golden.jsonl").readLines().filter { it.isNotBlank() }.map { Json.decodeFromString<Case>(it) }
        val retriever = Retriever(corpus)
        val llm = modelPath?.let { LiteRtLlm(it, Backend.CPU(), sampler = LiteRtLlm.GREEDY) } ?: scriptedLlm()
        val tally = Tally()
        cases.forEach { tally.run(it, retriever, AnswerPipeline(retriever, llm)) }
        llm.close()

        val real = modelPath != null
        val report = tally.report(if (real) "real:${File(modelPath).name}" else "fake", cases.size)
        write(report, if (real) "build/reports/eval-real.json" else "build/reports/eval.json")
        val failures = gate(report, if (real) REAL_BASELINE else FAKE_BASELINE, if (real) 1.0 / cases.size else 0.0)
        failures.forEach { System.err.println("FAIL: $it") }
        exitProcess(if (failures.isEmpty()) 0 else 1)
    }

private fun write(
    report: Report,
    out: String,
) {
    val json = Json { prettyPrint = true }.encodeToString(Report.serializer(), report)
    File(out).parentFile.mkdirs()
    File(out).writeText(json + "\n")
    println(json)
    println("wrote $out")
    println("MVP target hit@8 >= $MIN_HIT_AT_8: ${if (report.retrievalHitAt8 >= MIN_HIT_AT_8) "ok" else "not yet"}")
    val citationOk = report.citationAccuracy >= MIN_CITATION_ACCURACY
    println("MVP target citation >= $MIN_CITATION_ACCURACY: ${if (citationOk) "ok" else "not yet"}")
}
