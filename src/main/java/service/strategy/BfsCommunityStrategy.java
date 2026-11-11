package service.strategy;

import domain.Friendship;
import domain.User;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Finds communities with a breadth-first search over its own adjacency list.
 * Updates are cheap; the components are recomputed on every query.
 */
public class BfsCommunityStrategy implements CommunityStrategy {
    private final Map<Long, Set<Long>> adjacency = new HashMap<>();
    private final LongestPathCalculator longestPathCalculator;

    /**
     * Creates the strategy.
     *
     * @param longestPathCalculator the calculator used for the most sociable community
     */
    public BfsCommunityStrategy(LongestPathCalculator longestPathCalculator) {
        this.longestPathCalculator = longestPathCalculator;
    }

    /**
     * Rebuilds the adjacency list from the existing data.
     *
     * @param users       all users of the network
     * @param friendships all friendships of the network
     */
    @Override
    public void initialize(List<User> users, List<Friendship> friendships) {
        adjacency.clear();
        users.stream()
                .map(User::getId)
                .forEach(this::onUserAdded);
        friendships.forEach(friendship -> onFriendshipAdded(friendship.getUser1Id(), friendship.getUser2Id()));
    }

    /**
     * Adds the user as a node without friends.
     *
     * @param userId the id of the added user
     */
    @Override
    public void onUserAdded(Long userId) {
        adjacency.putIfAbsent(userId, new HashSet<>());
    }

    /**
     * Removes the user's node and any remaining links to it.
     *
     * @param userId the id of the removed user
     */
    @Override
    public void onUserRemoved(Long userId) {
        Set<Long> friends = adjacency.remove(userId);
        if (friends != null) {
            friends.stream()
                    .map(adjacency::get)
                    .filter(Objects::nonNull)
                    .forEach(friendsOfFriend -> friendsOfFriend.remove(userId));
        }
    }

    /**
     * Adds an edge in both directions.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    @Override
    public void onFriendshipAdded(Long userId1, Long userId2) {
        adjacency.computeIfAbsent(userId1, id -> new HashSet<>()).add(userId2);
        adjacency.computeIfAbsent(userId2, id -> new HashSet<>()).add(userId1);
    }

    /**
     * Removes the edge in both directions.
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
    }

    /**
     * Returns the number of communities.
     *
     * @return the number of connected components
     */
    @Override
    public int countCommunities() {
        return findComponents().size();
    }

    /**
     * Returns the community with the longest simple path.
     * If several communities have the same longest path, the first one found is returned.
     * The longest path of each community is computed only once.
     *
     * @return the ids of the users in that community, or an empty set if there are no users
     */
    @Override
    public Set<Long> mostSociableCommunity() {
        return findComponents().stream()
                .map(component -> Map.entry(component, longestPathCalculator.longestPath(component, adjacency)))
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(Collections.emptySet());
    }

    /**
     * Finds all connected components.
     * The component of every node is computed, and the duplicates
     * (nodes from the same component) are removed with distinct.
     *
     * @return the list of components, each as a set of user ids
     */
    private List<Set<Long>> findComponents() {
        return adjacency.keySet().stream()
                .map(this::componentOf)
                .distinct()
                .collect(Collectors.toList());
    }

    /**
     * Returns the connected component that contains the given node.
     *
     * @param start the node to start from
     * @return the ids of all nodes reachable from {@code start}, including it
     */
    private Set<Long> componentOf(Long start) {
        return expand(Set.of(start));
    }

    /**
     * Breadth-first expansion: adds all neighbours of the reached nodes,
     * one level at a time, until no new node can be reached.
     *
     * @param reached the nodes reached so far
     * @return the complete set of nodes reachable from {@code reached}
     */
    private Set<Long> expand(Set<Long> reached) {
        Set<Long> next = reached.stream()
                .flatMap(node -> adjacency.getOrDefault(node, Collections.emptySet()).stream())
                .collect(Collectors.toCollection(() -> new HashSet<>(reached)));
        return next.size() == reached.size() ? next : expand(next);
    }

    /**
     * Returns all communities.
     *
     * @return the list of communities, each as a set of user ids
     */
    @Override
    public List<Set<Long>> getCommunities() {
        return findComponents();
    }
}