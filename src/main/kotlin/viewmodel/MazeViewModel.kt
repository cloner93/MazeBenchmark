package viewmodel

import algorithms.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import maze.MazeGenerator
import model.*
import utils.BenchmarkRunner
import utils.MemoryBenchmark
import utils.toLogBlock
import java.util.concurrent.atomic.AtomicInteger

/**
 * MazeViewModel — the single source of truth for all application state.
 *
 * Architecture: MVVM with StateFlow.
 *   - [appState] is the canonical UI state — one immutable snapshot emitted per change.
 *   - [logLines] is a separate SharedFlow for the log viewer to avoid forcing a
 *     full grid recomposition on every log line append.
 *   - All mutations happen on [Dispatchers.Default] and are collected on the main thread
 *     by the Compose UI.
 *
 * Structured Concurrency:
 *   - [viewModelScope] is the root scope. Child coroutines inherit its lifecycle.
 *   - [solveJob] holds the currently running solver coroutine. Cancelling it
 *     propagates cancellation cooperatively through ensureActive() / delay() calls
 *     inside each solver, giving us safe teardown without force-killing threads.
 */
class MazeViewModel {

    // ── Scopes ────────────────────────────────────────────────────────────────
    val viewModelScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default + CoroutineName("MazeViewModel")
    )
    private var solveJob: Job? = null

    // ── State ─────────────────────────────────────────────────────────────────
    private val _appState = MutableStateFlow(AppState())
    val appState: StateFlow<AppState> = _appState.asStateFlow()

    private val _logLines = MutableSharedFlow<String>(
        replay = 500,        // Log viewer can scroll back through 500 lines
        extraBufferCapacity = 200
    )
    val logLines: SharedFlow<String> = _logLines.asSharedFlow()

    // ── Benchmarking counters ─────────────────────────────────────────────────
    private val coroutineJobCounter = AtomicInteger(0)

    // ── Algorithm registry ────────────────────────────────────────────────────
    private val solverRegistry: Map<AlgorithmType, MazeSolver> = mapOf(
        AlgorithmType.BFS               to BFSSolver(),
        AlgorithmType.DFS               to DFSSolver(),
        AlgorithmType.ASTAR             to AStarSolver(),
        AlgorithmType.DIJKSTRA          to DijkstraSolver(),
        AlgorithmType.GREEDY_BFS        to GreedyBestFirstSolver(),
        AlgorithmType.BIDIRECTIONAL_BFS to BidirectionalBFSSolver()
    )

    // ─────────────────────────────────────────────────────────────────────────
    // Public API — called from UI event handlers
    // ─────────────────────────────────────────────────────────────────────────

    /** Cancels any in-flight solver, then generates a fresh maze. */
    fun newMaze() {
        cancelSolve()
        viewModelScope.launch(CoroutineName("NewMaze")) {
            val state = _appState.value
            log("═══════════════════════════════════════════")
            log("  Generating new ${state.mazeSize}×${state.mazeSize} maze (${state.mazeComplexity.displayName})…")
            val grid = MazeGenerator.generate(state.mazeSize, state.mazeComplexity)
            _appState.update { it.copy(grid = grid, status = SolverStatus.IDLE, benchmarkResults = emptyList(), multiGrids = emptyMap()) }
            log("  Maze ready. Start=(${grid.start.row},${grid.start.col})  End=(${grid.end.row},${grid.end.col})")
            log("═══════════════════════════════════════════")
        }
    }

    /** Cancels any running solver and starts a fresh one for the selected algorithm. */
    fun solve() {
        val state = _appState.value
        val grid  = state.grid ?: return
        if (state.status == SolverStatus.SOLVING) {
            cancelSolve()
            return
        }

        if (state.selectedAlgorithm == AlgorithmType.COMPARE_ALL) {
            val algorithms = listOf(
                AlgorithmType.BFS, AlgorithmType.DFS, 
                AlgorithmType.ASTAR, AlgorithmType.DIJKSTRA,
                AlgorithmType.GREEDY_BFS, AlgorithmType.BIDIRECTIONAL_BFS
            )
            
            // Pre-populate multiGrids with clean copies
            val initialMultiGrids = algorithms.associateWith { resetGridVisuals(grid) }
            _appState.update { it.copy(multiGrids = initialMultiGrids, status = SolverStatus.SOLVING) }
            
            solveJob = viewModelScope.launch(CoroutineName("CompareAll")) {
                log("🚀 Starting concurrent comparison of ${algorithms.size} algorithms...")
                coroutineJobCounter.set(0)
                val memBefore = withContext(Dispatchers.IO) { MemoryBenchmark.baseline() }

                val jobs = algorithms.map { type ->
                    val solver = solverRegistry[type]!!
                    launch(CoroutineName("Solver-${solver.name}")) {
                        val callbacks = SolverCallbacks(
                            onGridUpdate = { newGrid ->
                                _appState.update { s -> 
                                    val newMulti = s.multiGrids.toMutableMap()
                                    newMulti[type] = newGrid
                                    s.copy(multiGrids = newMulti)
                                }
                            },
                            onLog = { msg -> log("[$type] $msg") },
                            onCoroutineJobLaunched = { coroutineJobCounter.incrementAndGet() }
                        )
                        solver.solve(initialMultiGrids[type]!!, state.stepDelayMs, callbacks, this)
                    }
                }
                
                jobs.joinAll()
                val memDelta = withContext(Dispatchers.IO) { MemoryBenchmark.delta(memBefore) }
                _appState.update { it.copy(status = SolverStatus.SOLVED) }
                log("🏁 Concurrent comparison finished. Total memory Δ: ${memDelta / 1024}KB")
            }
        } else {
            val solver = solverRegistry[state.selectedAlgorithm] ?: return
            solveJob = viewModelScope.launch(CoroutineName("Solver-${solver.name}")) {
                runSolver(solver, grid, state.stepDelayMs)
            }
        }
    }

    fun selectAlgorithm(type: AlgorithmType) {
        _appState.update { it.copy(selectedAlgorithm = type) }
        log("  Algorithm selected: ${type.displayName}")
    }

    fun setStepDelay(ms: Long) {
        _appState.update { it.copy(stepDelayMs = ms) }
    }

    fun setMazeSize(size: Int) {
        _appState.update { it.copy(mazeSize = size) }
    }

    fun setMazeComplexity(complexity: MazeComplexity) {
        _appState.update { it.copy(mazeComplexity = complexity) }
        log("  Maze complexity set to: ${complexity.displayName}")
    }

    fun cancelSolve() {
        solveJob?.cancel()
        solveJob = null
        _appState.update { it.copy(status = SolverStatus.CANCELLED) }
        log("⛔ Solve cancelled.")
    }

    fun shutdown() {
        viewModelScope.cancel()
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Internal helpers
    // ─────────────────────────────────────────────────────────────────────────

    private suspend fun runSolver(solver: MazeSolver, grid: MazeGrid, stepDelayMs: Long) {
        // ── Reset grid visual state ───────────────────────────────────────────
        val cleanGrid = resetGridVisuals(grid)
        _appState.update { it.copy(grid = cleanGrid, status = SolverStatus.SOLVING) }
        coroutineJobCounter.set(0)

        // ── Memory baseline ───────────────────────────────────────────────────
        val memBefore = withContext(Dispatchers.IO) { MemoryBenchmark.baseline() }
        log("  Memory baseline established: ${memBefore / 1024}KB used")

        val callbacks = SolverCallbacks(
            onGridUpdate = { newGrid ->
                _appState.update { it.copy(grid = newGrid) }
            },
            onLog = { msg -> log(msg) },
            onCoroutineJobLaunched = {
                coroutineJobCounter.incrementAndGet()
            }
        )

        // ── Timed execution ───────────────────────────────────────────────────
        val wallStart = System.currentTimeMillis()
        var calcTimeMs = 0L

        val result = try {
            val calcStart = System.nanoTime()
            val r = solver.solve(cleanGrid, stepDelayMs, callbacks, this.viewModelScope)
            calcTimeMs = (System.nanoTime() - calcStart) / 1_000_000
            r
        } catch (_: CancellationException) {
            SolveResult.Cancelled
        }

        val wallEnd = System.currentTimeMillis()

        // ── Memory delta ──────────────────────────────────────────────────────
        val memDelta = withContext(Dispatchers.IO) { MemoryBenchmark.delta(memBefore) }

        // ── Path stats ────────────────────────────────────────────────────────
        val pathLength = if (result is SolveResult.Solved) result.path.size else 0
        val cellsExplored = countExploredCells(_appState.value.grid)

        // ── Assemble benchmark ────────────────────────────────────────────────
        val benchmark = BenchmarkRunner.buildResult(
            algorithmName       = solver.name,
            wallStart           = wallStart,
            wallEnd             = wallEnd,
            calcTimeMs          = calcTimeMs,
            memoryDeltaBytes    = memDelta,
            pathLength          = pathLength,
            cellsExplored       = cellsExplored,
            coroutineJobsLaunched = coroutineJobCounter.get(),
            result              = result
        )

        // ── Update status ─────────────────────────────────────────────────────
        val newStatus = when (result) {
            is SolveResult.Solved     -> SolverStatus.SOLVED
            is SolveResult.Unsolvable -> SolverStatus.UNSOLVABLE
            is SolveResult.Cancelled  -> SolverStatus.CANCELLED
        }
        _appState.update { state ->
            state.copy(
                status = newStatus,
                benchmarkResults = state.benchmarkResults + benchmark
            )
        }

        log(benchmark.toLogBlock())
    }

    /** Strips PATH/HEAD/VISITED/SOLUTION colors, leaving only WALL/OPEN/START/END. */
    private fun resetGridVisuals(grid: MazeGrid): MazeGrid {
        val cells = grid.cells.copyOf()
        val transient = setOf(
            CellState.PATH.ordinal, CellState.HEAD.ordinal,
            CellState.VISITED.ordinal, CellState.SOLUTION.ordinal
        )
        for (i in cells.indices) {
            if (cells[i] in transient) cells[i] = CellState.OPEN.ordinal
        }
        return grid.copy(cells = cells)
    }

    private fun countExploredCells(grid: MazeGrid?): Int {
        grid ?: return 0
        val counted = setOf(
            CellState.VISITED.ordinal, CellState.PATH.ordinal,
            CellState.HEAD.ordinal, CellState.SOLUTION.ordinal
        )
        return grid.cells.count { it in counted }
    }

    private fun log(msg: String) {
        viewModelScope.launch(CoroutineName("Log")) {
            _logLines.emit(msg)
        }
    }
}
