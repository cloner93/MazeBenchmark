package utils

import model.BenchmarkResult
import model.SolveResult

/**
 * Utility object for JVM memory benchmarking.
 *
 * Strategy:
 *  1. Request GC to establish a clean heap baseline.
 *  2. Record used-heap before execution.
 *  3. After execution, request GC again then record used-heap.
 *  4. Delta = post - pre (negative deltas are clamped to 0 — they indicate
 *     GC collected more than the algorithm allocated, which is fine).
 *
 * This is an approximation: the JVM GC is not deterministic and
 * `System.gc()` is only a hint. For production profiling use JFR or async-profiler.
 */
object MemoryBenchmark {

    private val runtime: Runtime get() = Runtime.getRuntime()

    private fun usedMemory(): Long {
        val rt = runtime
        return rt.totalMemory() - rt.freeMemory()
    }

    /** Force GC and return current used heap in bytes. */
    fun baseline(): Long {
        repeat(2) {
            runtime.gc()
            Thread.sleep(10)
        }
        return usedMemory()
    }

    /** Measure delta since [beforeBytes] was recorded (after GC). */
    fun delta(beforeBytes: Long): Long {
        repeat(2) {
            runtime.gc()
            Thread.sleep(10)
        }
        val after = usedMemory()
        return maxOf(0L, after - beforeBytes)
    }
}

/**
 * Central benchmark runner.
 *
 * Wraps a solver invocation with timing and memory measurement,
 * then assembles a [BenchmarkResult].
 *
 * [coroutineJobCounter] is an AtomicInteger held by the ViewModel and
 * incremented by solver callbacks each time they spawn a child coroutine.
 */
object BenchmarkRunner {

    fun buildResult(
        algorithmName: String,
        wallStart: Long,
        wallEnd: Long,
        calcTimeMs: Long,
        memoryDeltaBytes: Long,
        pathLength: Int,
        cellsExplored: Int,
        coroutineJobsLaunched: Int,
        result: SolveResult
    ): BenchmarkResult {
        val totalWall = wallEnd - wallStart
        val animDelay = totalWall - calcTimeMs
        return BenchmarkResult(
            algorithmName      = algorithmName,
            totalWallTime      = totalWall,
            calcTimeMs         = calcTimeMs,
            animationDelayMs   = maxOf(0, animDelay),
            pathLength         = pathLength,
            cellsExplored      = cellsExplored,
            coroutineJobsLaunched = coroutineJobsLaunched,
            memoryDeltaBytes   = memoryDeltaBytes,
            result             = result
        )
    }
}

/** Formats a BenchmarkResult as a multi-line log block. */
fun BenchmarkResult.toLogBlock(): String = buildString {
    appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
    appendLine("  BENCHMARK REPORT — $algorithmName")
    appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
    appendLine("  Result        : ${when(result) {
        is SolveResult.Solved -> "SOLVED ✅"
        is SolveResult.Unsolvable -> "UNSOLVABLE ❌"
        is SolveResult.Cancelled  -> "CANCELLED ⛔"
    }}")
    appendLine("  Path Length   : ${if (pathLength > 0) "$pathLength cells" else "N/A"}")
    appendLine("  Cells Explored: $cellsExplored")
    appendLine("  ─────────────────────────────────────────")
    appendLine("  Wall Time     : ${totalWallTime}ms")
    appendLine("  Calc Time     : ${calcTimeMs}ms  (no animation delay)")
    appendLine("  Anim. Delay   : ${animationDelayMs}ms  (injected UI delay)")
    appendLine("  ─────────────────────────────────────────")
    appendLine("  Coroutine Jobs: $coroutineJobsLaunched")
    appendLine("  Memory Delta  : $formattedMemory")
    appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
}
