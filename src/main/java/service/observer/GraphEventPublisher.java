package service.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the list of listeners and notifies them about changes in the graph.
 * The services share one publisher, so a listener subscribes only once
 * and receives the events from all services.
 */
public class GraphEventPublisher {
    private final List<GraphChangeListener> listeners = new ArrayList<>();

    /**
     * Registers a listener that will receive all future events.
     *
     * @param listener the listener to register
     */
    public void subscribe(GraphChangeListener listener) {
        listeners.add(listener);
    }

    /**
     * Notifies all listeners that a user was added.
     *
     * @param userId the id of the added user
     */
    public void notifyUserAdded(Long userId) {
        listeners.forEach(listener -> listener.onUserAdded(userId));
    }

    /**
     * Notifies all listeners that a user was removed.
     *
     * @param userId the id of the removed user
     */
    public void notifyUserRemoved(Long userId) {
        listeners.forEach(listener -> listener.onUserRemoved(userId));
    }

    /**
     * Notifies all listeners that a friendship was added.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    public void notifyFriendshipAdded(Long userId1, Long userId2) {
        listeners.forEach(listener -> listener.onFriendshipAdded(userId1, userId2));
    }

    /**
     * Notifies all listeners that a friendship was removed.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    public void notifyFriendshipRemoved(Long userId1, Long userId2) {
        listeners.forEach(listener -> listener.onFriendshipRemoved(userId1, userId2));
    }
}