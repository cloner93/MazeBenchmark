package utils

import model.BenchmarkResult
import model.SolveResult
import java.lang.management.ManagementFactory
import java.lang.management.ThreadMXBean

/**
 * Utility object for JVM memory benchmarking.
 *
 * Strategy:
 *  Uses ThreadMXBean to measure bytes allocated by the current thread.
 *  This is much more accurate than System.gc() as it doesn't depend on
 *  non-deterministic GC behavior and only measures allocations from the
 *  relevant thread(s).
 */
object MemoryBenchmark {

    private val threadMXBean: ThreadMXBean = ManagementFactory.getThreadMXBean()

    init {
        if (threadMXBean is com.sun.management.ThreadMXBean) {
            if (threadMXBean.isThreadAllocatedMemorySupported) {
                threadMXBean.isThreadAllocatedMemoryEnabled = true
            }
        }
    }

    private fun getAllocatedBytes(): Long {
        return if (threadMXBean is com.sun.management.ThreadMXBean && threadMXBean.isThreadAllocatedMemoryEnabled) {
            threadMXBean.getThreadAllocatedBytes(Thread.currentThread().id)
        } else {
            // Fallback to heap usage if ThreadAllocatedMemory is not available
            val runtime = Runtime.getRuntime()
            runtime.totalMemory() - runtime.freeMemory()
        }
    }

    /** Returns current allocated bytes for the calling thread. */
    fun baseline(): Long = getAllocatedBytes()

    /** Measure delta since [beforeBytes] was recorded. */
    fun delta(beforeBytes: Long): Long {
        val after = getAllocatedBytes()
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
