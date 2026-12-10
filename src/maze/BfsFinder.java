/**
 * ES234317-Algorithm and Data Structures
 * Semester Ganjil, 2026/2027
 * Group Capstone Project
 * Group #14
 * 1 - 5026251180 - Naila Izzati Belladiva (naaichandesu)
 * 2 - 5026251188 - Refa Thalita Ardila (RefaThalita188)
 * 3 - 5026251206 - Ghania Parsa Rasheeda Ramadhani Wachid (ghaniaparsa)
*/ 
package maze;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class BfsFinder implements PathFinder {
    @Override
    public List<Cell> path(Maze maze, Cell from, Cell to) {
        // TODO C: FIFO frontier, discovery record, parents, then route reconstruction.
        if (maze == null || from == null || to == null) {
            return List.of();
        }
        if (!maze.open(from) || !maze.open(to)) {
            return List.of();
        }
        if (from.equals(to)) {
            return List.of(from);
        }

        Queue<Cell> frontier = new ArrayDeque<>();
        Set<Cell> visited = new HashSet<>();
        Map<Cell, Cell> parent = new HashMap<>();

        frontier.add(from);
        visited.add(from);

        while (!frontier.isEmpty()) {
            Cell current = frontier.remove();
            if (current.equals(to)) {
                return reconstruct(parent, from, to);
            }
            for (Cell next : maze.neighbours(current)) {
                if (visited.add(next)) {
                    parent.put(next, current);
                    frontier.add(next);
                }
            }
        }

        return List.of();
    }

    private List<Cell> reconstruct(Map<Cell, Cell> parent, Cell from, Cell to) {
        List<Cell> route = new ArrayList<>();
        for (Cell at = to; at != null; at = parent.get(at)) {
            route.add(at);
            if (at.equals(from)) {
                break;
            }
        }
        Collections.reverse(route);
        return route;
    }
}
