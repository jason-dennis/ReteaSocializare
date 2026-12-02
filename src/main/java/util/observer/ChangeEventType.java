package util.observer;

/**
 * The kind of change that happened to the data.
 */
public enum ChangeEventType {
    /** An entity was added. */
    ADD,
    /** An entity was modified. */
    UPDATE,
    /** An entity was deleted. */
    DELETE
}