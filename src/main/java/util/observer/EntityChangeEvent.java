package util.observer;

/**
 * Event sent by a service after it changed the data.
 */
public class EntityChangeEvent implements Event {
    private final ChangeEventType type;

    /**
     * Creates an event.
     *
     * @param type the kind of change
     */
    public EntityChangeEvent(ChangeEventType type) {
        this.type = type;
    }

    /**
     * Returns the kind of change.
     *
     * @return the kind of change
     */
    public ChangeEventType getType() {
        return type;
    }
}