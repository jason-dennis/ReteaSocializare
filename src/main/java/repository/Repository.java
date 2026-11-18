package repository;

import domain.Entity;
import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Generic storage for entities, identified by their id.
 *
 * @param <ID> the type of the entity identifier
 * @param <E>  the type of entity stored
 */
public interface Repository<ID, E extends Entity<ID>> {

    /**
     * Saves a new entity.
     *
     * @param entity the entity to save
     * @throws DuplicateEntityException if an entity with the same id already exists
     */
    void save(E entity);

    /**
     * Deletes the entity with the given id.
     *
     * @param id the id of the entity to delete
     * @return the deleted entity
     * @throws EntityNotFoundException if no entity has the given id
     */
    E delete(ID id);

    /**
     * Finds the entity with the given id.
     *
     * @param id the id to search for
     * @return the entity, or an empty Optional if it does not exist
     */
    Optional<E> findById(ID id);

    /**
     * Returns all stored entities.
     *
     * @return a copy of all entities
     */
    List<E> findAll();

    /**
     * Returns all stored entities that satisfy the given filter.
     *
     * @param filter the condition an entity must satisfy to be included
     * @return a new list with the matching entities; empty if none match
     */
    default List<E> findAll(Predicate<E> filter){
        return findAll().stream()
                .filter(filter)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    /**
     * Updates an existing entity.
     *
     * @param entity the entity with the new data
     * @return an empty Optional if the entity was updated,
     *         or the entity if no entity with its id exists
     * @throws IllegalArgumentException      if the entity is null
     * @throws UnsupportedOperationException if the storage does not support updates
     */
    default Optional<E> update(E entity) {
        throw new UnsupportedOperationException("Update is supported only for database storage.");
    }
}