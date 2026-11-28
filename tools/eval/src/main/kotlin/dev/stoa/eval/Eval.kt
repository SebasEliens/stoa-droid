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

const val FAKE_BASELINE = "metrics/eval.json"
const val REAL_BASELINE = "metrics/eval-real.json"

/**
 * No metric may drop below the committed baseline by more than [tolerance]. MVP thresholds are targets, only
 * reported. The fake eval allows no drop; the real eval allows one case's worth (1/cases).
 */
internal fun regressions(
    report: Report,
    base: Report,
    tolerance: Double = 0.0,
): List<String> =
    listOf(
        Triple("retrievalHitAt8", base.retrievalHitAt8, report.retrievalHitAt8),
        Triple("citationAccuracy", base.citationAccuracy, report.citationAccuracy),
        Triple("quoteCoverage", base.quoteCoverage, report.quoteCoverage),
        Triple("exactQuoteRate", base.exactQuoteRate, report.exactQuoteRate),
    ).filter { (_, was, now) -> now < was - tolerance - 1e-9 }
        .map { (name, was, now) -> "$name dropped $was -> $now" }

data class GateResult(
    val failures: List<String>,
    val notes: List<String> = emptyList(),
)

/** Compares a run with the baseline at [path]. No baseline yet passes, with a note. */
fun compareWithBaseline(
    report: Report,
    baseline: Report?,
    path: String,
    tolerance: Double,
): GateResult =
    if (baseline == null) {
        GateResult(emptyList(), listOf("no baseline at $path yet, nothing to compare; the owner approves the first"))
    } else {
        GateResult(regressions(report, baseline, tolerance).map { "$it (baseline $path, tolerance $tolerance)" })
    }

data class BaselineVersion(
    val commit: String,
    val message: String,
    val report: Report,
)

/** Each version of a baseline (oldest first) may not lower a metric or the case count without a trailer. */
fun ratchetViolations(
    history: List<BaselineVersion>,
    path: String = FAKE_BASELINE,
): List<String> =
    history.zipWithNext().flatMap { (older, newer) ->
        if (newer.message.lines().any { it.startsWith("Baseline-lowered:") }) return@flatMap emptyList()
        val (was, now) = older.report.cases to newer.report.cases
        val drops =
            regressions(newer.report, older.report) + listOfNotNull("cases dropped $was -> $now".takeIf { now < was })
        drops.map {
            "$path at ${newer.commit}: $it (if deliberate, add a 'Baseline-lowered: <reason>' trailer)"
        }
    }

private fun git(vararg args: String): String {
    val p = ProcessBuilder("git", *args).redirectError(ProcessBuilder.Redirect.DISCARD).start()
    val out = p.inputStream.bufferedReader().readText()
    check(p.waitFor() == 0) { "git ${args.first()} failed" }
    return out
}

/** Null only without git or in a shallow clone; an unreadable version throws, so the gate fails closed. */
private fun baselineHistory(path: String): List<BaselineVersion>? =
    runCatching { git("rev-parse", "--is-shallow-repository").trim() }.getOrNull()?.takeIf { it == "false" }?.let {
        val shas = git("log", "--reverse", "--format=%H", "--", path).lines().filter { it.isNotBlank() }
        val committed =
            shas.map { sha ->
                BaselineVersion(
                    sha.take(12),
                    git("log", "-1", "--format=%B", sha),
                    Json.decodeFromString(git("show", "$sha:$path")),
                )
            }
        committed + BaselineVersion("working tree", "", Json.decodeFromString(File(path).readText()))
    }

private fun ratchet(path: String): List<String> {
    if (!File(path).exists()) return emptyList()
    val history = baselineHistory(path)
    if (history == null) System.err.println("WARN: git history unavailable or shallow, $path ratchet skipped")
    return history?.let { ratchetViolations(it, path) }.orEmpty()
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

private fun gate(
    report: Report,
    path: String,
    tolerance: Double,
): List<String> {
    val baseline = File(path).takeIf { it.exists() }?.let { Json.decodeFromString<Report>(it.readText()) }
    val result = compareWithBaseline(report, baseline, path, tolerance)
    result.notes.forEach { println("NOTE: $it") }
    // Both ratchets read only git history, so the fake run in CI also guards the real baseline.
    return result.failures + ratchet(FAKE_BASELINE) + ratchet(REAL_BASELINE)
}
