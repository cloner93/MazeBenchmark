package di

import org.koin.dsl.module
import viewmodel.MazeViewModel
import algorithms.*
import model.AlgorithmType

val appModule = module {
    // Registry of solvers
    single<Map<AlgorithmType, MazeSolver>> {
        mapOf(
            AlgorithmType.BFS               to BFSSolver(),
            AlgorithmType.DFS               to DFSSolver(),
            AlgorithmType.ASTAR             to AStarSolver(),
            AlgorithmType.DIJKSTRA          to DijkstraSolver(),
            AlgorithmType.GREEDY_BFS        to GreedyBestFirstSolver(),
            AlgorithmType.BIDIRECTIONAL_BFS to BidirectionalBFSSolver()
        )
    }

    // ViewModel depends on the registry
    single { MazeViewModel(get()) }
}
