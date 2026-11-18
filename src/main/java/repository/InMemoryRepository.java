package repository;

import domain.Entity;
import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Repository that keeps entities in memory, in a map indexed by id.
 *
 * @param <ID> the type of the entity identifier
 * @param <E>  the type of entity stored
 */
public class InMemoryRepository<ID, E extends Entity<ID>> implements Repository<ID, E> {
    private final Map<ID, E> entities = new HashMap<>();

    /**
     * Saves a new entity. If the entity has no id, it receives the id given by {@link #generateId()}.
     *
     * @param entity the entity to save
     * @throws IllegalArgumentException if the entity is null, or it has no id and this repository does not generate ids
     * @throws DuplicateEntityException if an entity with the same id already exists
     */
    @Override
    public void save(E entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity must not be null.");
        }
        if (entity.getId() == null) {
            ID generatedId = generateId();
            if (generatedId == null) {
                throw new IllegalArgumentException("Id must not be null.");
            }
            entity.setId(generatedId);
        }
        if (entities.containsKey(entity.getId())) {
            throw new DuplicateEntityException("An entity with id " + entity.getId() + " already exists.");
        }
        entities.put(entity.getId(), entity);
    }

    /**
     * Returns the id for a new entity that is saved without one.
     * By default ids are not generated; subclasses that store entities with
     * generated ids override this method.
     *
     * @return the new id, or null if this repository does not generate ids
     */
    protected ID generateId() {
        return null;
    }

    /**
     * Deletes the entity with the given id.
     *
     * @param id the id of the entity to delete
     * @return the deleted entity
     * @throws IllegalArgumentException if the id is null
     * @throws EntityNotFoundException  if no entity has the given id
     */
    @Override
    public E delete(ID id) {
        if (id == null) {
            throw new IllegalArgumentException("Id must not be null.");
        }
        E removed = entities.remove(id);
        if (removed == null) {
            throw new EntityNotFoundException("No entity with id " + id + " exists.");
        }
        return removed;
    }

    /**
     * Finds the entity with the given id.
     *
     * @param id the id to search for
     * @return the entity, or an empty Optional if it does not exist
     * @throws IllegalArgumentException if the id is null
     */
    @Override
    public Optional<E> findById(ID id) {
        if (id == null) {
            throw new IllegalArgumentException("Id must not be null.");
        }
        return Optional.ofNullable(entities.get(id));
    }

    /**
     * Returns all stored entities.
     * The returned list is a copy, so it can be safely iterated
     * while entities are deleted from the repository.
     *
     * @return a copy of all entities
     */
    @Override
    public List<E> findAll() {
        return List.copyOf(entities.values());
    }
}