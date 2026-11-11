package service.observer;

/**
 * Receives notifications when the graph of the social network changes.
 * Users are the nodes of the graph, friendships are the edges.
 */
public interface GraphChangeListener {

    /**
     * Called after a user was added.
     *
     * @param userId the id of the added user
     */
    void onUserAdded(Long userId);

    /**
     * Called after a user was removed.
     * All friendships of the user are reported as removed before this call.
     *
     * @param userId the id of the removed user
     */
    void onUserRemoved(Long userId);

    /**
     * Called after a friendship was added.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    void onFriendshipAdded(Long userId1, Long userId2);

    /**
     * Called after a friendship was removed.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    void onFriendshipRemoved(Long userId1, Long userId2);
}