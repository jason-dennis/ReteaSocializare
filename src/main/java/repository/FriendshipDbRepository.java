package repository;

import domain.Friendship;
import domain.Pair;
import validation.Validator;

import java.util.List;
import java.util.Optional;

/**
 * Skeleton of the database repository for friendships.
 * It receives the validator and the connection parameters, but the operations
 * are not implemented yet; they will use JDBC in lab 4.
 */
public class FriendshipDbRepository implements Repository<Pair<Long, Long>, Friendship> {
    private static final String NOT_IMPLEMENTED = "Database persistence for friendships is not implemented yet.";

    private final Validator<Friendship> validator;
    private final String url;
    private final String user;
    private final String password;

    /**
     * Creates the repository.
     *
     * @param validator the validator for friendships
     * @param url       the database url
     * @param user      the database user
     * @param password  the database password
     */
    public FriendshipDbRepository(Validator<Friendship> validator, String url, String user, String password) {
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    /**
     * Not implemented yet.
     *
     * @param entity the friendship to save
     * @throws UnsupportedOperationException always
     */
    @Override
    public void save(Friendship entity) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /**
     * Not implemented yet.
     *
     * @param id the id of the friendship to delete
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public Friendship delete(Pair<Long, Long> id) {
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
    public Optional<Friendship> findById(Pair<Long, Long> id) {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }

    /**
     * Not implemented yet.
     *
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public List<Friendship> findAll() {
        throw new UnsupportedOperationException(NOT_IMPLEMENTED);
    }
}