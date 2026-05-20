package algorithms

import model.*
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertIs
import kotlinx.coroutines.test.runTest

class SolverTest {
    
    private val simple3x3Grid = MazeGrid(
        rows = 3,
        cols = 3,
        cells = intArrayOf(
            CellState.START.ordinal, CellState.OPEN.ordinal, CellState.OPEN.ordinal,
            CellState.WALL.ordinal,  CellState.WALL.ordinal,  CellState.OPEN.ordinal,
            CellState.OPEN.ordinal,  CellState.OPEN.ordinal,  CellState.END.ordinal
        ),
        start = Cell(0, 0),
        end = Cell(2, 2)
    )

    private val callbacks = SolverCallbacks(
        onGridUpdate = {},
        onLog = {},
        onCoroutineJobLaunched = {},
        checkPause = {}
    )

    @Test
    fun testAStarSolvesSimpleMaze() = runTest {
        val solver = AStarSolver()
        val result = solver.solve(simple3x3Grid, 0, callbacks, this)
        assertIs<SolveResult.Solved>(result)
        assertTrue(result.path.isNotEmpty())
        assertTrue(result.path.contains(Cell(0, 0)))
        assertTrue(result.path.contains(Cell(2, 2)))
    }

    @Test
    fun testBFSSolvesSimpleMaze() = runTest {
        val solver = BFSSolver()
        val result = solver.solve(simple3x3Grid, 0, callbacks, this)
        assertIs<SolveResult.Solved>(result)
        assertTrue(result.path.isNotEmpty())
    }
}
