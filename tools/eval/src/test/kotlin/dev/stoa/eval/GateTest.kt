package dev.stoa.eval

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The real-model gate: a run may fall at most one case's worth (1/cases) below metrics/eval-real.json. */
class GateTest {
    private val base = Report("real:model.litertlm", 20, 0.8, 0.7, 0.9, 0.95)
    private val oneCase = 1.0 / base.cases

    private fun gate(
        report: Report,
        baseline: Report? = base,
    ) = compareWithBaseline(report, baseline, REAL_BASELINE, oneCase)

    @Test
    fun `an identical run passes`() {
        assertTrue(gate(base).failures.isEmpty())
    }

    @Test
    fun `a drop of exactly one case passes`() {
        val report = base.copy(retrievalHitAt8 = 0.75, citationAccuracy = 0.65, quoteCoverage = 0.85)
        assertTrue(gate(report).failures.isEmpty())
    }

    @Test
    fun `a drop of more than one case fails and names the metric`() {
        val failures = gate(base.copy(citationAccuracy = 0.6)).failures
        assertEquals(1, failures.size)
        assertTrue(failures.single().startsWith("citationAccuracy dropped 0.7 -> 0.6"), failures.single())
        assertTrue(REAL_BASELINE in failures.single())
    }

    @Test
    fun `a missing baseline passes with a notice`() {
        val result = gate(base.copy(retrievalHitAt8 = 0.0), baseline = null)
        assertTrue(result.failures.isEmpty())
        assertEquals(1, result.notes.size)
        assertTrue("no baseline at $REAL_BASELINE" in result.notes.single())
    }

    @Test
    fun `the fake gate still allows no drop`() {
        val fake = base.copy(mode = "fake")
        val failures = compareWithBaseline(fake.copy(exactQuoteRate = 0.94), fake, FAKE_BASELINE, 0.0).failures
        assertEquals(1, failures.size)
        assertTrue(failures.single().startsWith("exactQuoteRate"))
    }

    @Test
    fun `the real baseline ratchet names its own file`() {
        val history =
            listOf(BaselineVersion("a", "x", base), BaselineVersion("b", "y", base.copy(retrievalHitAt8 = 0.7)))
        val violations = ratchetViolations(history, REAL_BASELINE)
        assertEquals(1, violations.size)
        assertTrue(violations.single().startsWith("$REAL_BASELINE at b:"), violations.single())
    }
}
