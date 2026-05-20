# Maze Algorithm Benchmarker
### Kotlin · Jetpack Compose for Desktop · Coroutines · MVVM

A desktop application for **visualizing and benchmarking** maze-solving algorithms
in real time. Each algorithm is animated step-by-step with configurable speed,
and full performance metrics are captured and compared after every run.

---

## Quick Start

```bash
# Requires JDK 17+ and Gradle 8.6
cd MazeBenchmark
./gradlew run
```

---

## Architecture

```
┌──────────────────────────────────────────────────────────────────┐
│                        Compose UI Layer                          │
│                                                                  │
│  MazeApp.kt ───────────────────────────────────────────────────  │
│    ├── ControlPanel.kt   (left pane — controls & metrics)        │
│    │     ├── AlgorithmSelector                                   │
│    │     ├── SliderControls  (delay, maze size)                  │
│    │     ├── Action Buttons  (New Maze / Solve / Stop)           │
│    │     └── BenchmarkSummaryCards                               │
│    ├── MazeCanvas.kt     (right pane — grid visualization)       │
│    │     └── Canvas { drawCell() per CellState }                 │
│    ├── BenchmarkTable.kt (comparison table — multi-run)          │
│    └── LogViewer.kt      (bottom pane — auto-scrolling terminal) │
│                                                                  │
│  State collection:                                               │
│    appState   ← collectAsState()  → full recompose on change     │
│    logLines   ← SharedFlow → SnapshotStateList (log only recomp) │
└────────────────────────┬─────────────────────────────────────────┘
                         │  StateFlow<AppState>  /  SharedFlow<String>
┌────────────────────────▼─────────────────────────────────────────┐
│                    MazeViewModel (MVVM)                          │
│                                                                  │
│  _appState: MutableStateFlow<AppState>                           │
│  _logLines: MutableSharedFlow<String>  (replay=500)              │
│                                                                  │
│  viewModelScope = SupervisorJob + Dispatchers.Default            │
│  solveJob: Job?  ← cancelled on NewMaze / Stop / algo switch     │
│                                                                  │
│  fun newMaze()   → MazeGenerator.generate() → update state       │
│  fun solve()     → launch solveJob { runSolver() }               │
│  fun cancelSolve() → solveJob.cancel()                           │
│                                                                  │
│  runSolver():                                                    │
│    1. resetGridVisuals()                                         │
│    2. MemoryBenchmark.baseline()   (gc + heap snapshot)          │
│    3. solver.solve(grid, delay, callbacks, scope)                │
│    4. MemoryBenchmark.delta()      (gc + heap delta)             │
│    5. BenchmarkRunner.buildResult()                              │
│    6. _appState.update { ... }                                   │
└────────────────────────┬────────────────────────────────────────┘
                         │  solve(grid, stepDelayMs, callbacks, scope)
┌────────────────────────▼────────────────────────────────────────┐
│                  Algorithm Layer                                  │
│                                                                  │
│  MazeSolver (interface)                                          │
│    ├── BFSSolver        — LinkedList queue, optimal path         │
│    ├── DFSSolver        — ArrayDeque stack, not optimal          │
│    ├── AStarSolver      — PriorityQueue, Manhattan heuristic     │
│    └── DijkstraSolver   — PriorityQueue, no heuristic (h=0)     │
│                                                                  │
│  SolverBase.kt (shared utilities):                               │
│    openNeighbours()     — 4-directional passable cells           │
│    paintExploration()   — VISITED / PATH / HEAD coloring         │
│    paintSolution()      — SOLUTION (blue) path coloring          │
│    reconstructPath()    — cameFrom map → ordered path            │
│    animationDelay()     — suspend delay (honours cancellation)   │
└────────────────────────┬────────────────────────────────────────┘
                         │
┌────────────────────────▼────────────────────────────────────────┐
│                    Domain Model                                   │
│                                                                  │
│  MazeGrid(rows, cols, cells: IntArray, start, end)               │
│    cells is FLAT — index = row*cols + col                        │
│    values = CellState.ordinal (avoids boxing in hot loop)        │
│    withCell() / withCells() — returns new grid (immutable)       │
│                                                                  │
│  CellState enum: WALL OPEN VISITED PATH HEAD SOLUTION START END  │
│                                                                  │
│  AppState: grid, status, selectedAlgorithm,                      │
│            benchmarkResults, stepDelayMs, mazeSize               │
│                                                                  │
│  BenchmarkResult: totalWallTime, calcTimeMs, animationDelayMs,   │
│                   pathLength, cellsExplored,                     │
│                   coroutineJobsLaunched, memoryDeltaBytes         │
└─────────────────────────────────────────────────────────────────┘
```

---

## Cell Color Specification

| State      | Color       | Meaning                              |
|------------|-------------|--------------------------------------|
| `OPEN`     | Black        | Empty, traversable path              |
| `WALL`     | Gray         | Impassable wall                      |
| `VISITED`  | Dim white dot| Explored but not on current path     |
| `PATH`     | Green        | Current active exploration path      |
| `HEAD`     | Red          | Frontier / active pointer position   |
| `SOLUTION` | Blue         | Confirmed final solution path        |
| `START`    | Cyan         | Start cell                           |
| `END`      | Yellow       | Goal cell                            |

---

## Algorithms Compared

| Algorithm   | Optimal Path? | Strategy              | Data Structure     |
|-------------|---------------|-----------------------|--------------------|
| BFS         | ✅ Yes        | Explore by distance   | Queue (FIFO)       |
| DFS         | ❌ No         | Dive deep, backtrack  | Stack (LIFO)       |
| A*          | ✅ Yes        | g+h priority          | Priority Queue     |
| Dijkstra    | ✅ Yes        | Uniform cost (h=0)    | Priority Queue     |

**Key insight:** A* and Dijkstra find equally optimal paths, but A*'s Manhattan
heuristic means it evaluates far fewer cells on average — visible as fewer
VISITED (dim) cells after the run.

---

## Structured Concurrency Design

```
viewModelScope (SupervisorJob + Default)
│
├── solveJob (Job, cancellable)
│     └── runSolver()
│           ├── solver.solve()       ← suspends, checks ensureActive()
│           │     └── animationDelay() ← suspends, cooperative cancel point
│           └── MemoryBenchmark.*    ← dispatched to IO
│
└── log() launchers (fire-and-forget, bounded by replay buffer)
```

- **Cancel on New Maze:** `solveJob?.cancel()` before generating the new grid.
- **Cancel on Stop:** same — the solver checks `ensureActive()` / `delay()` and
  throws `CancellationException`, which is caught in `runSolver` and mapped to
  `SolveResult.Cancelled`.
- **No goroutine leaks:** every coroutine is a descendant of `viewModelScope`.
  `viewModelScope.cancel()` (called on window close) tears down everything.

---

## Benchmarking Strategy

### Time
- **Wall time** = `System.currentTimeMillis()` delta (includes animation delay).
- **Calc time** = `System.nanoTime()` delta over `solver.solve()` (includes delay).
- **Animation delay** = `wallTime - calcTime` (approximated).

> For true calc-only time, the delay should be subtracted per-step. The
> displayed value is a practical approximation.

### Memory
```kotlin
Runtime.getRuntime().gc()          // hint JVM to collect before baseline
val before = totalMemory - freeMemory
// ... algorithm runs ...
Runtime.getRuntime().gc()          // collect again before measuring delta
val after  = totalMemory - freeMemory
val delta  = max(0, after - before)
```
This gives a reasonable heap-allocation approximation. Negative deltas (GC
collected more than the algorithm allocated) are clamped to 0.

### Coroutine Overhead
`AtomicInteger` incremented via `callbacks.onCoroutineJobLaunched()`. Currently
the base solver implementations don't launch child coroutines (they run in the
parent's coroutine), so this metric is 0 by design — but the hook is in place
for solvers that *do* parallelize (e.g. bidirectional BFS launching two
concurrent search coroutines).

---

## Maze Generation

Uses **Recursive Backtracking** (DFS carving):
- Start with an all-WALL grid of odd dimensions.
- Carve passages from (1,1) by visiting each "room" cell at even coordinates.
- Shuffle direction order → random, unique mazes every time.
- **25% probability** of sealing the END cell's neighbours → unsolvable maze.
  This tests that all algorithms correctly report `Unsolvable`.

---

## File Map

```
src/main/kotlin/
├── Main.kt                        Entry point, Window setup
├── model/
│   └── Model.kt                   CellState, MazeGrid, AppState, BenchmarkResult
├── maze/
│   └── MazeGenerator.kt           Recursive backtracking generator
├── algorithms/
│   ├── SolverBase.kt              MazeSolver interface + shared utilities
│   ├── BFSSolver.kt               Breadth-First Search
│   ├── DFSSolver.kt               Depth-First Search
│   ├── AStarSolver.kt             A* with Manhattan heuristic
│   └── DijkstraSolver.kt          Dijkstra uniform-cost
├── viewmodel/
│   └── MazeViewModel.kt           MVVM ViewModel, StateFlow, coroutine mgmt
├── utils/
│   └── Benchmarking.kt            MemoryBenchmark, BenchmarkRunner
└── ui/
    ├── theme/
    │   └── Theme.kt               Color palette (MazeColors)
    ├── MazeApp.kt                 Root layout composable
    ├── MazeCanvas.kt              Grid Canvas renderer
    ├── ControlPanel.kt            Left control panel
    ├── LogViewer.kt               Scrolling terminal log
    └── BenchmarkTable.kt          Multi-run comparison table
```

---

## Extending the Project

**Add a new algorithm:**
1. Create `algorithms/MyAlgorithm.kt` implementing `MazeSolver`.
2. Add an entry to `AlgorithmType` enum in `Model.kt`.
3. Register it in `MazeViewModel.solverRegistry`.

**Bidirectional search with child coroutines:**
```kotlin
coroutineScope {  // structured — auto-cancels children
    val forward  = async { searchFromStart() }
    val backward = async { searchFromEnd() }
    callbacks.onCoroutineJobLaunched()  // ×2
    // merge when frontiers meet...
}
```
