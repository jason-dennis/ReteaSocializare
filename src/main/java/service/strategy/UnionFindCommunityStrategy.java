package service.strategy;

import domain.Friendship;
import domain.User;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds communities with a Union-Find (disjoint set) structure.
 * Adding users and friendships updates the structure immediately and keeps
 * the number of communities ready. Union-Find cannot split sets, so after a removal
 * the structure is marked as outdated and rebuilt once, at the next query.
 */
public class UnionFindCommunityStrategy implements CommunityStrategy {
    private final Map<Long, Set<Long>> adjacency = new HashMap<>();
    private final Map<Long, Long> parent = new HashMap<>();
    private final Map<Long, Integer> size = new HashMap<>();
    private final LongestPathCalculator longestPathCalculator;
    private int componentCount = 0;
    private boolean outdated = false;

    /**
     * Creates the strategy.
     *
     * @param longestPathCalculator the calculator used for the most sociable community
     */
    public UnionFindCommunityStrategy(LongestPathCalculator longestPathCalculator) {
        this.longestPathCalculator = longestPathCalculator;
    }

    /**
     * Rebuilds the adjacency list and the Union-Find structure from the existing data.
     *
     * @param users       all users of the network
     * @param friendships all friendships of the network
     */
    @Override
    public void initialize(List<User> users, List<Friendship> friendships) {
        adjacency.clear();
        for (User user : users) {
            adjacency.putIfAbsent(user.getId(), new HashSet<>());
        }
        for (Friendship friendship : friendships) {
            addEdge(friendship.getUser1Id(), friendship.getUser2Id());
        }
        rebuild();
    }

    /**
     * Adds the user as a new community of one.
     *
     * @param userId the id of the added user
     */
    @Override
    public void onUserAdded(Long userId) {
        if (adjacency.putIfAbsent(userId, new HashSet<>()) == null && !outdated) {
            makeSet(userId);
        }
    }

    /**
     * Removes the user and marks the structure as outdated.
     *
     * @param userId the id of the removed user
     */
    @Override
    public void onUserRemoved(Long userId) {
        Set<Long> friends = adjacency.remove(userId);
        if (friends != null) {
            for (Long friend : friends) {
                Set<Long> friendsOfFriend = adjacency.get(friend);
                if (friendsOfFriend != null) {
                    friendsOfFriend.remove(userId);
                }
            }
        }
        outdated = true;
    }

    /**
     * Adds the edge and joins the two communities.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    @Override
    public void onFriendshipAdded(Long userId1, Long userId2) {
        addEdge(userId1, userId2);
        if (!outdated) {
            union(userId1, userId2);
        }
    }

    /**
     * Removes the edge and marks the structure as outdated.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    @Override
    public void onFriendshipRemoved(Long userId1, Long userId2) {
        Set<Long> friends1 = adjacency.get(userId1);
        if (friends1 != null) {
            friends1.remove(userId2);
        }
        Set<Long> friends2 = adjacency.get(userId2);
        if (friends2 != null) {
            friends2.remove(userId1);
        }
        outdated = true;
    }

    /**
     * Returns the number of communities.
     *
     * @return the number of connected components
     */
    @Override
    public int countCommunities() {
        ensureUpToDate();
        return componentCount;
    }

    /**
     * Returns the community with the longest simple path.
     * If several communities have the same longest path, the first one found is returned.
     *
     * @return the ids of the users in that community, or an empty set if there are no users
     */
    @Override
    public Set<Long> mostSociableCommunity() {
        ensureUpToDate();
        Set<Long> best = Collections.emptySet();
        int bestLength = -1;
        for (Set<Long> component : groupComponents()) {
            int length = longestPathCalculator.longestPath(component, adjacency);
            if (length > bestLength) {
                bestLength = length;
                best = component;
            }
        }
        return best;
    }

    /**
     * Adds an edge to the adjacency list, in both directions.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    private void addEdge(Long userId1, Long userId2) {
        adjacency.computeIfAbsent(userId1, id -> new HashSet<>()).add(userId2);
        adjacency.computeIfAbsent(userId2, id -> new HashSet<>()).add(userId1);
    }

    /**
     * Rebuilds the structure if a removal made it outdated.
     */
    private void ensureUpToDate() {
        if (outdated) {
            rebuild();
        }
    }

    /**
     * Rebuilds the Union-Find structure from the adjacency list.
     */
    private void rebuild() {
        parent.clear();
        size.clear();
        componentCount = 0;
        for (Long userId : adjacency.keySet()) {
            makeSet(userId);
        }
        for (Map.Entry<Long, Set<Long>> entry : adjacency.entrySet()) {
            for (Long friend : entry.getValue()) {
                union(entry.getKey(), friend);
            }
        }
        outdated = false;
    }

    /**
     * Groups the users by the root of their set.
     *
     * @return the list of components, each as a set of user ids
     */
    private List<Set<Long>> groupComponents() {
        Map<Long, Set<Long>> byRoot = new HashMap<>();
        for (Long userId : adjacency.keySet()) {
            byRoot.computeIfAbsent(find(userId), root -> new HashSet<>()).add(userId);
        }
        return new ArrayList<>(byRoot.values());
    }

    /**
     * Creates a new set containing only the given user.
     *
     * @param userId the user
     */
    private void makeSet(Long userId) {
        parent.put(userId, userId);
        size.put(userId, 1);
        componentCount++;
    }

    /**
     * Finds the root of the user's set, compressing the path along the way.
     *
     * @param userId the user
     * @return the root of the set
     */
    private Long find(Long userId) {
        Long root = parent.get(userId);
        if (!root.equals(userId)) {
            root = find(root);
            parent.put(userId, root);
        }
        return root;
    }

    /**
     * Joins the sets of two users, attaching the shorter tree under the taller one.
     *
     * @param userId1 one user
     * @param userId2 the other user
     */
    private void union(Long userId1, Long userId2) {
        Long root1 = find(userId1);
        Long root2 = find(userId2);
        if (root1.equals(root2)) {
            return;
        }
        int size1 = size.get(root1);
        int size2 = size.get(root2);
        if (size1 < size2) {
            parent.put(root1, root2);
            size.put(root2, size1 + size2);
        } else {
            parent.put(root2, root1);
            size.put(root1, size1 + size2);
        }
        componentCount--;
    }

    /**
     * Returns all communities.
     *
     * @return the list of communities, each as a set of user ids
     */
    @Override
    public List<Set<Long>> getCommunities() {
        ensureUpToDate();
        return groupComponents();
    }
}