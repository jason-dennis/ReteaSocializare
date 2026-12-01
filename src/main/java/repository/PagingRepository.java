package repository;

import domain.Entity;
import util.paging.Page;
import util.paging.Pageable;

/**
 * A repository that can also return its entities one page at a time.
 *
 * @param <ID> the type of the entity id
 * @param <E>  the type of the entity
 */
public interface PagingRepository<ID, E extends Entity<ID>> extends Repository<ID, E> {

    /**
     * Returns the requested page of entities, ordered by id.
     *
     * @param pageable the page number and the page size
     * @return the entities on the page and the total number of entities;
     *         the page is empty if it comes after the last page
     * @throws IllegalArgumentException      if pageable is null
     * @throws exceptions.RepositoryException if the storage cannot be accessed
     */
    Page<E> findAllOnPage(Pageable pageable);
}