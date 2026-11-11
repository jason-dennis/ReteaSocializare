package domain;

import java.util.Objects;

/**
 * Base class for all domain entities.
 * Two entities are considered equal if they have the same identifier.
 *
 * @param <ID> the type of the entity identifier
 */
public abstract class Entity<ID> {
    private ID id;

    /**
     * Returns the identifier of this entity.
     *
     * @return the identifier
     */
    public ID getId() {
        return id;
    }

    /**
     * Sets the identifier of this entity.
     *
     * @param id the new identifier
     */
    public void setId(ID id) {
        this.id = id;
    }

    /**
     * Compares this entity with another object by identifier.
     *
     * @param o the object to compare with
     * @return true if the object is an entity of the same class with the same identifier
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Entity<?> other = (Entity<?>) o;
        return Objects.equals(id, other.id);
    }

    /**
     * Returns a hash code based on the identifier.
     *
     * @return the hash code
     */
    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}