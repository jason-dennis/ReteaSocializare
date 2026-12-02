package util.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Base class for observables. Keeps the list of observers and sends events to all of them.
 * The services extend it, so the code for observers is written only once.
 *
 * @param <E> the type of the events sent
 */
public abstract class AbstractObservable<E extends Event> implements Observable<E> {
    private final List<Observer<E>> observers = new ArrayList<>();

    /**
     * Registers an observer.
     *
     * @param observer the observer to add
     */
    @Override
    public void addObserver(Observer<E> observer) {
        observers.add(observer);
    }

    /**
     * Unregisters an observer.
     *
     * @param observer the observer to remove
     */
    @Override
    public void removeObserver(Observer<E> observer) {
        observers.remove(observer);
    }

    /**
     * Sends an event to all registered observers.
     *
     * @param event the event to send
     */
    @Override
    public void notifyObservers(E event) {
        observers.forEach(observer -> observer.update(event));
    }
}