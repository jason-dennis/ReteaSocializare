package repository;

import domain.User;

/**
 * Keeps users in memory.
 * A new user saved without an id receives the largest stored id plus one.
 */
public class UserInMemoryRepository extends InMemoryRepository<Long, User> {

    /**
     * Returns the id for a new user: the largest stored id plus one, or 1 if there are no users.
     *
     * @return the new id
     */
    @Override
    protected Long generateId() {
        return findAll().stream()
                .mapToLong(User::getId)
                .max()
                .orElse(0) + 1;
    }
}
