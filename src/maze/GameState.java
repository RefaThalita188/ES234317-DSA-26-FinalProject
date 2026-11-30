package maze;

import java.util.List;

public final class GameState {
    private final Maze maze;
    private final PathFinder finder;
    private Cell player;
    private int moves;

    public GameState(Maze maze, PathFinder finder) {
        this.maze = maze;
        this.finder = finder;
        reset();
    }

    public Maze maze() { return maze; }
    public Cell player() { return player; }
    public int moves() { return moves; }
    public boolean won() { return player.equals(maze.exit()); }

    public void reset() {
        player = maze.start();
        moves = 0;
    }

    /** Return true only when the move is applied. */
    public boolean move(int dr, int dc) {
<<<<<<< HEAD

        if (player.equals(maze.exit())) 
            return false;
        if (Math.abs(dr) + Math.abs(dc) != 1) 
            return false;
        Cell dest = player.offset(dr, dc);
        if (!maze.neighbours(player).contains(dest)) 
            return false;
        player = dest;
=======
        if (won()) {
        // TODO B: allow one legal orthogonal step before victory. Count it once.
        return false; 
   }
        Cell target = player.offset(dr, dc);
        if (!maze.neighbours(player).contains(target)) {
            return false;
        }
        player = target;
>>>>>>> b967c4e89c66eed68183b8358cefbc5d132a8c42
        moves++;
        return true;
    }


    public List<Cell> route() { return finder.path(maze, player, maze.exit()); }
}