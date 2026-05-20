package model

import kotlinx.serialization.Serializable

// ─────────────────────────────────────────────────────────────────────────────
// Cell state enum — drives all color decisions in the UI
// ─────────────────────────────────────────────────────────────────────────────
@Serializable
enum class CellState {
    WALL,       // Gray  — impassable
    OPEN,       // Black — empty, not yet visited
    VISITED,    // Dim white — explored but not on current path
    PATH,       // Green — current active exploration path
    HEAD,       // Red   — frontier / active position
    SOLUTION,   // Blue  — confirmed final solution path
    START,      // Bright cyan — start marker
    END         // Bright yellow — goal marker
}

// ─────────────────────────────────────────────────────────────────────────────
// Immutable value representing a single cell position
// ─────────────────────────────────────────────────────────────────────────────
@Serializable
data class Cell(val row: Int, val col: Int)

// ─────────────────────────────────────────────────────────────────────────────
// Immutable snapshot of the entire maze grid — this is what StateFlow emits.
// Using a flat IntArray for maximum recomposition efficiency (avoids boxing).
// ─────────────────────────────────────────────────────────────────────────────
@Serializable
data class MazeGrid(
    val rows: Int,
    val cols: Int,
    // Flat array: index = row * cols + col; value = CellState.ordinal
    val cells: IntArray,
    val start: Cell,
    val end: Cell
) {
    operator fun get(row: Int, col: Int): CellState =
        CellState.entries[cells[row * cols + col]]

    fun inBounds(row: Int, col: Int): Boolean =
        row in 0 until rows && col in 0 until cols

    /** Returns a new grid with a single cell changed — O(n) copy but safe for state. */
    fun withCell(row: Int, col: Int, state: CellState): MazeGrid {
        val newCells = cells.copyOf()
        newCells[row * cols + col] = state.ordinal
        return copy(cells = newCells)
    }

    /** Batch-update several cells at once — single copy per call. */
    fun withCells(updates: List<Pair<Cell, CellState>>): MazeGrid {
        val newCells = cells.copyOf()
        for ((cell, state) in updates) {
            newCells[cell.row * cols + cell.col] = state.ordinal
        }
        return copy(cells = newCells)
    }

    // Required because IntArray uses reference equality by default
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MazeGrid) return false
        return rows == other.rows && cols == other.cols &&
               cells.contentEquals(other.cells) &&
               start == other.start && end == other.end
    }

    override fun hashCode(): Int {
        var result = rows
        result = 31 * result + cols
        result = 31 * result + cells.contentHashCode()
        result = 31 * result + start.hashCode()
        result = 31 * result + end.hashCode()
        return result
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Sealed result from a solver run
// ─────────────────────────────────────────────────────────────────────────────
@Serializable
sealed class SolveResult {
    @Serializable
    data class Solved(val path: List<Cell>) : SolveResult()
    @Serializable
    object Unsolvable : SolveResult()
    @Serializable
    object Cancelled : SolveResult()
}

// ─────────────────────────────────────────────────────────────────────────────
// Benchmarking metrics captured per algorithm run
// ─────────────────────────────────────────────────────────────────────────────
@Serializable
data class BenchmarkResult(
    val algorithmName: String,
    val totalWallTime: Long,           // ms — wall clock including animation delay
    val calcTimeMs: Long,              // ms — pure computation (no delays)
    val animationDelayMs: Long,        // ms — total injected delay
    val pathLength: Int,               // cells in final solution path (0 = unsolvable)
    val cellsExplored: Int,            // unique cells visited
    val coroutineJobsLaunched: Int,    // coroutine overhead counter
    val memoryDeltaBytes: Long,        // approx heap delta after GC baseline
    val result: SolveResult
) {
    val isOptimal: Boolean get() = result is SolveResult.Solved
    val formattedMemory: String get() = when {
        memoryDeltaBytes < 1024 -> "${memoryDeltaBytes}B"
        memoryDeltaBytes < 1024 * 1024 -> "${"%.1f".format(memoryDeltaBytes / 1024.0)}KB"
        else -> "${"%.2f".format(memoryDeltaBytes / (1024.0 * 1024.0))}MB"
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// UI-level application state — the single source of truth for the ViewModel
// ─────────────────────────────────────────────────────────────────────────────
enum class SolverStatus { IDLE, SOLVING, SOLVED, UNSOLVABLE, CANCELLED }

enum class MazeComplexity(val displayName: String) {
    SINGLE_PATH("Single Solution (Perfect)"),
    MULTIPLE_PATHS("Multiple Paths (Braid)"),
    UNSOLVABLE("No Solution (Blocked)")
}

enum class GeneratorType(val displayName: String) {
    DFS("Recursive Backtracking (DFS)"),
    PRIMS("Randomized Prim's")
}

data class AppState(
    val grid: MazeGrid? = null,
    /** Holds separate grids for concurrent comparison mode. */
    val multiGrids: Map<AlgorithmType, MazeGrid> = emptyMap(),
    val status: SolverStatus = SolverStatus.IDLE,
    val selectedAlgorithm: AlgorithmType = AlgorithmType.BFS,
    val benchmarkResults: List<BenchmarkResult> = emptyList(),
    val stepDelayMs: Long = 30L,
    val mazeSize: Int = 25,               // grid is mazeSize × mazeSize
    val mazeComplexity: MazeComplexity = MazeComplexity.SINGLE_PATH,
    val generatorType: GeneratorType = GeneratorType.DFS,
    val isPaused: Boolean = false
)

enum class AlgorithmType(val displayName: String) {
    BFS("BFS — Breadth-First Search"),
    DFS("DFS — Depth-First Search"),
    ASTAR("A* — Heuristic Search"),
    DIJKSTRA("Dijkstra — Uniform Cost"),
    GREEDY_BFS("Greedy BFS — Heuristic Only"),
    BIDIRECTIONAL_BFS("Bidirectional BFS"),
    COMPARE_ALL("Compare All (Concurrent)")
}
