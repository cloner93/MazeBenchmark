package algorithms

import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import model.Cell
import model.CellState
import model.MazeGrid
import model.SolveResult
import java.util.PriorityQueue

/**
 * Dijkstra's Shortest Path solver.
 *
 * Dijkstra is functionally equivalent to A* with h(n)=0 — it's BFS with a
 * priority queue ordered by accumulated cost. On a uniform-weight grid it
 * finds the optimal path but typically explores more cells than A* because
 * it has no directional bias toward the goal.
 *
 * Including both Dijkstra and A* makes the benchmarking comparison compelling:
 * same path quality, but different cells-explored counts and speed.
 *
 * Visualization:
 *   - Priority queue cells (frontier) → PATH
 *   - Finalized cells → VISITED
 *   - Currently popped cell → HEAD
 */
class DijkstraSolver : MazeSolver {

    override val name = "Dijkstra — Uniform Cost"

    private data class Node(val cell: Cell, val cost: Int) : Comparable<Node> {
        override fun compareTo(other: Node): Int = this.cost.compareTo(other.cost)
    }

    override suspend fun solve(
        grid: MazeGrid,
        stepDelayMs: Long,
        callbacks: SolverCallbacks,
        scope: CoroutineScope
    ): SolveResult = coroutineScope {

        callbacks.onLog("▶ Parallel Dijkstra starting...")

        val pq       = PriorityQueue<Node>()
        val dist     = mutableMapOf<Cell, Int>().withDefault { Int.MAX_VALUE }
        val cameFrom = mutableMapOf<Cell, Cell>()
        val settled  = mutableSetOf<Cell>()
        val mutex    = kotlinx.coroutines.sync.Mutex()

        dist[grid.start] = 0
        pq.add(Node(grid.start, 0))

        var currentGrid = grid
        var steps = 0
        var foundPath: List<Cell>? = null

        while (pq.isNotEmpty() && foundPath == null) {
            ensureActive()

            // Process all nodes with the same minimum cost in parallel
            val batch = mutableListOf<Node>()
            val minCost = pq.peek().cost
            while (pq.isNotEmpty() && pq.peek().cost == minCost) {
                batch.add(pq.poll())
            }

            val jobs = batch.map { (current, currentDist) ->
                launch {
                    callbacks.onCoroutineJobLaunched()
                    
                    val skip = mutex.withLock {
                        if (current in settled) true 
                        else {
                            settled.add(current)
                            false
                        }
                    }
                    if (skip) return@launch

                    if (current == grid.end) {
                        mutex.withLock {
                            if (foundPath == null) {
                                foundPath = reconstructPath(cameFrom, grid.start, grid.end)
                            }
                        }
                        return@launch
                    }

                    for (neighbour in grid.openNeighbours(current)) {
                        val newDist = currentDist + 1
                        mutex.withLock {
                            if (neighbour !in settled && newDist < dist.getValue(neighbour)) {
                                dist[neighbour] = newDist
                                cameFrom[neighbour] = current
                                pq.add(Node(neighbour, newDist))
                            }
                        }
                    }
                }
            }
            
            jobs.joinAll()
            steps += batch.size

            // ── Animation frame ────────────────────────────────────────────
            val pathUpdates = mutableListOf<Pair<Cell, CellState>>()
            mutex.withLock {
                for (s in settled) {
                    if (s != grid.start && s != grid.end) {
                        pathUpdates += s to CellState.VISITED
                    }
                }
                for (node in pq) {
                    if (node.cell != grid.start && node.cell != grid.end && node.cell !in settled) {
                        pathUpdates += node.cell to CellState.PATH
                    }
                }
                for (node in batch) {
                    if (node.cell != grid.start && node.cell != grid.end) {
                        pathUpdates += node.cell to CellState.HEAD
                    }
                }
            }

            currentGrid = currentGrid.withCells(pathUpdates)
            callbacks.onGridUpdate(currentGrid)

            if (foundPath != null) break
            animationDelay(stepDelayMs, callbacks)
        }

        val finalPath = foundPath
        if (finalPath != null) {
            currentGrid = currentGrid.paintSolution(finalPath)
            callbacks.onGridUpdate(currentGrid)
            callbacks.onLog("✅ Parallel Dijkstra solved in $steps steps | Path length: ${finalPath.size}")
            SolveResult.Solved(finalPath)
        } else {
            callbacks.onLog("❌ Dijkstra priority queue empty — no solution exists")
            SolveResult.Unsolvable
        }
    }
}
