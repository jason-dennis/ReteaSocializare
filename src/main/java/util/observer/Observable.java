package util.observer;
/**
 * An object that notifies its observers when it changes.
 *
 * @param <E> the type of the events sent
 */
public interface Observable<E extends Event> {

    /**
     * Registers an observer.
     *
     * @param observer the observer to add
     */
    void addObserver(Observer<E> observer);

    /**
     * Unregisters an observer.
     *
     * @param observer the observer to remove
     */
    void removeObserver(Observer<E> observer);

    /**
     * Sends an event to all registered observers.
     *
     * @param event the event to send
     */
    void notifyObservers(E event);
}