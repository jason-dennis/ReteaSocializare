package util.observer;

/**
 * An object that is notified when an {@link Observable} changes.
 *
 * @param <E> the type of the events received
 */
public interface Observer<E extends Event> {

    /**
     * Called by the observable after a change.
     *
     * @param event the event describing the change
     */
    void update(E event);
}