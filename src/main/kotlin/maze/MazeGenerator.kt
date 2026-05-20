package maze

import model.Cell
import model.CellState
import model.MazeComplexity
import model.MazeGrid
import kotlin.random.Random

/**
 * Generates mazes using Recursive Backtracking (Depth-First carving).
 *
 * The algorithm carves passages on a grid where every cell starts as a WALL.
 * Cells at even (row, col) positions are "room" cells; odd positions remain walls
 * unless carved through. This guarantees perfect mazes (exactly one path between
 * any two reachable rooms) by construction.
 */
object MazeGenerator {

    /**
     * @param size   The outer dimension of the grid (must be odd for correct carving).
     * @param complexity The desired maze complexity (0, 1, or multiple solutions).
     * @param random Seed-able random for reproducibility in tests.
     */
    fun generate(
        size: Int,
        complexity: MazeComplexity = MazeComplexity.SINGLE_PATH,
        random: Random = Random
    ): MazeGrid {
        // Snap to odd size so carving works correctly
        val dim = if (size % 2 == 0) size + 1 else size

        // Start with everything WALL
        val cells = IntArray(dim * dim) { CellState.WALL.ordinal }

        fun idx(r: Int, c: Int) = r * dim + c
        fun set(r: Int, c: Int, state: CellState) { cells[idx(r, c)] = state.ordinal }

        // ── Recursive DFS carving ─────────────────────────────────────────────
        fun carve(row: Int, col: Int) {
            set(row, col, CellState.OPEN)

            // The four cardinal directions, each stepping 2 cells (room → room)
            val directions = mutableListOf(
                Pair(-2, 0), Pair(2, 0), Pair(0, -2), Pair(0, 2)
            ).also { it.shuffle(random) }

            for ((dr, dc) in directions) {
                val nr = row + dr
                val nc = col + dc
                if (nr in 0 until dim && nc in 0 until dim &&
                    cells[idx(nr, nc)] == CellState.WALL.ordinal
                ) {
                    // Knock down the wall between current and neighbour
                    set(row + dr / 2, col + dc / 2, CellState.OPEN)
                    carve(nr, nc)
                }
            }
        }

        // Carve from top-left room cell (1,1)
        carve(1, 1)

        // ── Place start and end ───────────────────────────────────────────────
        val start = Cell(1, 1)
        val end   = Cell(dim - 2, dim - 2)

        set(start.row, start.col, CellState.START)
        set(end.row,   end.col,   CellState.END)

        // ── Handle complexity ────────────────────────────────────────────────
        when (complexity) {
            MazeComplexity.UNSOLVABLE -> {
                MazeUtils.sealAroundCell(cells, dim, end)
            }
            MazeComplexity.MULTIPLE_PATHS -> {
                MazeUtils.addLoops(cells, dim, random)
            }
            MazeComplexity.SINGLE_PATH -> {
                // Standard perfect maze — no changes needed
            }
        }

        return MazeGrid(
            rows  = dim,
            cols  = dim,
            cells = cells,
            start = start,
            end   = end
        )
    }
}
