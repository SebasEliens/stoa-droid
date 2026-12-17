package dev.stoa.eval

import kotlinx.serialization.json.Json
import java.io.File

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

/** The run against its baseline, plus the history ratchet of both baselines. */
internal fun gate(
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
