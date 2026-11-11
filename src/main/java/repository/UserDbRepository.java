package repository;

import domain.User;
import validation.Validator;

import java.util.List;
import java.util.Optional;

/**
 * Skeleton of the database repository for users.
 * It receives the validator and the connection parameters, but the operations
 * are not implemented yet; they will use JDBC in lab 4.
 */
public class UserDbRepository implements Repository<Long, User> {
    private static final String NOT_IMPLEMENTED = "Database persistence for users is not implemented yet.";

    private final Validator<User> validator;
    private final String url;
    private final String user;
    private final String password;

    /**
     * Creates the repository.
     *
     * @param validator the validator for users
     * @param url       the database url
     * @param user      the database user
     * @param password  the database password
     */
    public UserDbRepository(Validator<User> validator, String url, String user, String password) {
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * Not implemented yet.
     *
     * @param entity the user to save
     * @throws UnsupportedOperationException always
     */
    @Override
    public void save(User entity) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /**
     * Not implemented yet.
     *
     * @param id the id of the user to delete
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public User delete(Long id) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /**
     * Not implemented yet.
     *
     * @param id the id to search for
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public Optional<User> findById(Long id) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /**
     * Not implemented yet.
     *
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public List<User> findAll() {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }
}