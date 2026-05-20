package algorithms

import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import model.Cell
import model.CellState
import model.MazeGrid
import model.SolveResult
import java.util.*

/**
 * Bidirectional BFS solver.
 *
 * Runs two BFS searches simultaneously: one from the Start and one from the End.
 * When the two frontiers meet, a path is found.
 *
 * Demonstrates structured concurrency by launching two child coroutines.
 */
class BidirectionalBFSSolver : MazeSolver {

    override val name = "Bidirectional BFS"

    override suspend fun solve(
        grid: MazeGrid,
        stepDelayMs: Long,
        callbacks: SolverCallbacks,
        scope: CoroutineScope
    ): SolveResult = coroutineScope {

        callbacks.onLog("▶ Bidirectional BFS starting...")
        
        val startQueue = LinkedList<Cell>()
        val endQueue   = LinkedList<Cell>()
        
        val startVisited = mutableMapOf<Cell, Cell?>() // cell -> parent
        val endVisited   = mutableMapOf<Cell, Cell?>()   // cell -> parent
        
        startQueue.add(grid.start)
        startVisited[grid.start] = null
        
        endQueue.add(grid.end)
        endVisited[grid.end] = null

        val mutex = Mutex()
        var meetingPoint: Cell? = null
        var currentGrid = grid

        // Helper to update UI safely
        suspend fun updateUI() {
            mutex.withLock {
                val updates = mutableListOf<Pair<Cell, CellState>>()
                
                // Start side
                for (v in startVisited.keys) {
                    if (v != grid.start && v != grid.end) {
                        updates += v to if (v in startQueue) CellState.PATH else CellState.VISITED
                    }
                }
                // End side
                for (v in endVisited.keys) {
                    if (v != grid.start && v != grid.end) {
                        updates += v to if (v in endQueue) CellState.PATH else CellState.VISITED
                    }
                }
                // Heads
                startQueue.lastOrNull()?.let { if (it != grid.start && it != grid.end) updates += it to CellState.HEAD }
                endQueue.lastOrNull()?.let { if (it != grid.end && it != grid.start) updates += it to CellState.HEAD }

                currentGrid = currentGrid.withCells(updates)
                callbacks.onGridUpdate(currentGrid)
            }
        }

        callbacks.onCoroutineJobLaunched() // Forward job
        callbacks.onCoroutineJobLaunched() // Backward job

        val forwardJob = launch {
            while (isActive && meetingPoint == null && startQueue.isNotEmpty()) {
                val current = startQueue.poll()
                for (next in grid.openNeighbours(current)) {
                    mutex.withLock {
                        if (next in endVisited) {
                            meetingPoint = next
                            startVisited[next] = current
                            return@launch
                        }
                        if (next !in startVisited) {
                            startVisited[next] = current
                            startQueue.add(next)
                        }
                    }
                }
                updateUI()
                animationDelay(stepDelayMs, callbacks)
            }
        }

        val backwardJob = launch {
            while (isActive && meetingPoint == null && endQueue.isNotEmpty()) {
                val current = endQueue.poll()
                for (next in grid.openNeighbours(current)) {
                    mutex.withLock {
                        if (next in startVisited) {
                            meetingPoint = next
                            endVisited[next] = current
                            return@launch
                        }
                        if (next !in endVisited) {
                            endVisited[next] = current
                            endQueue.add(next)
                        }
                    }
                }
                updateUI()
                animationDelay(stepDelayMs, callbacks)
            }
        }

        // Wait for either a meeting or both exhausted
        while (meetingPoint == null && (forwardJob.isActive || backwardJob.isActive)) {
            yield()
        }
        
        forwardJob.cancelAndJoin()
        backwardJob.cancelAndJoin()

        val mp = meetingPoint
        if (mp != null) {
            val path = reconstructBidirectionalPath(startVisited, endVisited, grid.start, grid.end, mp)
            currentGrid = currentGrid.paintSolution(path)
            callbacks.onGridUpdate(currentGrid)
            callbacks.onLog("✅ Bidirectional BFS met at (${mp.row}, ${mp.col}) | Path length: ${path.size}")
            SolveResult.Solved(path)
        } else {
            callbacks.onLog("❌ Bidirectional BFS frontiers never met.")
            SolveResult.Unsolvable
        }
    }

    private fun reconstructBidirectionalPath(
        startVisited: Map<Cell, Cell?>,
        endVisited: Map<Cell, Cell?>,
        start: Cell,
        end: Cell,
        meetingPoint: Cell
    ): List<Cell> {
        val path = mutableListOf<Cell>()
        
        // From meeting point back to start
        var curr: Cell? = meetingPoint
        while (curr != null) {
            path.add(curr)
            curr = startVisited[curr]
        }
        path.reverse()
        
        // From meeting point's parent in end-search to end
        curr = endVisited[meetingPoint]
        while (curr != null) {
            path.add(curr)
            curr = endVisited[curr]
        }
        
        return path
    }
}
