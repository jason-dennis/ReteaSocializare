package service.strategy;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Computes the exact length of the longest simple path in a connected component,
 * using backtracking. The length is the number of edges on the path.
 */
public class LongestPathCalculator {

    /**
     * Computes the length of the longest simple path in a component.
     *
     * @param component the users of the component
     * @param adjacency for each user, the set of their friends
     * @return the number of edges on the longest simple path
     */
    public int longestPath(Set<Long> component, Map<Long, Set<Long>> adjacency) {
        if (component.size() <= 1) {
            return 0;
        }
        Search search = new Search(adjacency, component.size() - 1);
        for (Long start : component) {
            search.startFrom(start);
            if (search.best == search.limit) {
                break;
            }
        }
        return search.best;
    }

    /**
     * Holds the state of one search: the visited users and the best length found so far.
     */
    private static class Search {
        private final Map<Long, Set<Long>> adjacency;
        private final int limit;
        private final Set<Long> visited = new HashSet<>();
        private int best = 0;

        /**
         * Creates a search over the given graph.
         *
         * @param adjacency for each user, the set of their friends
         * @param limit     the maximum possible path length (component size minus one)
         */
        Search(Map<Long, Set<Long>> adjacency, int limit) {
            this.adjacency = adjacency;
            this.limit = limit;
        }

        /**
         * Explores all simple paths that start from the given user.
         *
         * @param start the first user of the paths
         */
        void startFrom(Long start) {
            visited.add(start);
            extend(start, 0);
            visited.remove(start);
        }

        /**
         * Extends the current path from its last user, trying every unvisited friend.
         *
         * @param current the last user on the current path
         * @param length  the number of edges on the current path
         */
        private void extend(Long current, int length) {
            best = Math.max(best, length);
            if (best == limit) {
                return;
            }
            if (length + countReachableUnvisited(current) <= best) {
                return;
            }
            for (Long next : neighbors(current)) {
                if (!visited.contains(next)) {
                    visited.add(next);
                    extend(next, length + 1);
                    visited.remove(next);
                    if (best == limit) {
                        return;
                    }
                }
            }
        }

        /**
         * Counts the unvisited users that can still be reached from the given user
         * without passing through visited ones. The current path can grow by at most
         * this many edges, so it is used to abandon branches that cannot beat the best length.
         *
         * @param from the user to start from
         * @return the number of reachable unvisited users
         */
        private int countReachableUnvisited(Long from) {
            Set<Long> seen = new HashSet<>();
            Deque<Long> queue = new ArrayDeque<>();
            queue.add(from);
            while (!queue.isEmpty()) {
                Long node = queue.poll();
                for (Long next : neighbors(node)) {
                    if (!visited.contains(next) && seen.add(next)) {
                        queue.add(next);
                    }
                }
            }
            return seen.size();
        }

        /**
         * Returns the friends of a user, or an empty set if they have none.
         *
         * @param userId the user
         * @return the set of friends
         */
        private Set<Long> neighbors(Long userId) {
            return adjacency.getOrDefault(userId, Collections.emptySet());
        }
    }
}