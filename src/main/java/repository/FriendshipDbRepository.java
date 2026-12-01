package repository;

import domain.Friendship;
import domain.Pair;
import domain.User;
import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;
import util.paging.Page;
import util.paging.Pageable;
import validation.Validator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Repository for friendships stored in a PostgreSQL database, accessed through JDBC.
 * A friendship is identified by the pair of user ids, stored with the smaller id first.
 * Every operation opens its own connection.
 */
public class FriendshipDbRepository implements Repository<Pair<Long, Long>, Friendship> {
    private static final String UNIQUE_VIOLATION = "23505";
    private static final String INSERT =
            "INSERT INTO friendships (id1, id2, friends_from) VALUES (?, ?, ?)";
    private static final String UPDATE =
            "UPDATE friendships SET friends_from = ? WHERE id1 = ? AND id2 = ?";
    private static final String DELETE =
            "DELETE FROM friendships WHERE id1 = ? AND id2 = ? RETURNING id1, id2, friends_from";
    private static final String FIND_BY_ID =
            "SELECT id1, id2, friends_from FROM friendships WHERE id1 = ? AND id2 = ?";
    private static final String FIND_ALL =
            "SELECT id1, id2, friends_from FROM friendships ORDER BY id1, id2";

    private static final String FIND_FRIENDS_PAGE =
            "SELECT u.id, u.username, u.first_name, u.last_name, COUNT(*) OVER() AS total "
                    + "FROM friendships f "
                    + "JOIN users u ON u.id = CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END "
                    + "WHERE f.id1 = ? OR f.id2 = ? "
                    + "ORDER BY u.id "
                    + "LIMIT ? OFFSET ?";
    private static final String COUNT_FRIENDS =
            "SELECT COUNT(*) FROM friendships WHERE id1 = ? OR id2 = ?";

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
     * Returns the requested page of friends of a user, ordered by id.
     * The friends and their total number are read with a single SELECT.
     *
     * @param userId   the id of the user whose friends are returned
     * @param pageable the page number and the page size
     * @return the friends on the page and the total number of friends;
     *         the page is empty if it comes after the last page
     * @throws IllegalArgumentException if userId or pageable is null
     * @throws exceptions.RepositoryException      if the database cannot be accessed
     */
    public Page<User> findFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null || pageable == null) {
            throw new IllegalArgumentException("User id and pageable must not be null.");
        }
        try (Connection connection = getConnection()) {
            List<User> friends = new ArrayList<>();
            int total = 0;
            try (PreparedStatement statement = connection.prepareStatement(FIND_FRIENDS_PAGE)) {
                statement.setLong(1, userId);
                statement.setLong(2, userId);
                statement.setLong(3, userId);
                statement.setInt(4, pageable.pageSize());
                statement.setLong(5, (long) pageable.pageNumber() * pageable.pageSize());
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        friends.add(mapUser(resultSet));
                        total = resultSet.getInt("total");
                    }
                }
            }

            if (friends.isEmpty() && pageable.pageNumber() > 0) {
                try (PreparedStatement statement = connection.prepareStatement(COUNT_FRIENDS)) {
                    statement.setLong(1, userId);
                    statement.setLong(2, userId);
                    try (ResultSet resultSet = statement.executeQuery()) {
                        resultSet.next();
                        total = resultSet.getInt(1);
                    }
                }
            }

            return new Page<>(friends, total);
        } catch (SQLException e) {
            throw SqlErrorTranslator.translate(e);
        }
    }

    /**
     * Creates a user from the current row of a result set.
     *
     * @param resultSet the result set, positioned on a row
     * @return the user
     * @throws SQLException if a column cannot be read
     */
    private User mapUser(ResultSet resultSet) throws SQLException {
        return new User(resultSet.getLong("id"),
                resultSet.getString("username"),
                resultSet.getString("first_name"),
                resultSet.getString("last_name"));
    }

    /**
     * Saves a new friendship.
     *
     * @param entity the friendship to save
     * @throws IllegalArgumentException        if the friendship is null
     * @throws exceptions.ValidationException  if the friendship is invalid
     * @throws DuplicateEntityException        if the friendship already exists
     * @throws exceptions.RepositoryException  if the database cannot be accessed or a user does not exist
     */
    @Override
    public void save(Friendship entity) {
        requireNonNull(entity, "Friendship must not be null.");
        validator.validate(entity);
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setLong(1, entity.getUser1Id());
            statement.setLong(2, entity.getUser2Id());
            statement.setTimestamp(3, Timestamp.valueOf(entity.getFriendsFrom()));
            statement.executeUpdate();
        } catch (SQLException e) {
            if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
                throw new DuplicateEntityException("The friendship between " + entity.getUser1Id()
                        + " and " + entity.getUser2Id() + " already exists.");
            }
            throw SqlErrorTranslator.translate(e);
        }
    }

    /**
     * Updates the date of an existing friendship.
     *
     * @param entity the friendship with the new date
     * @return an empty Optional if the friendship was updated,
     *         or the friendship if it does not exist
     * @throws IllegalArgumentException        if the friendship is null
     * @throws exceptions.ValidationException  if the friendship is invalid
     * @throws exceptions.RepositoryException  if the database cannot be accessed
     */
    @Override
    public Optional<Friendship> update(Friendship entity) {
        requireNonNull(entity, "Friendship must not be null.");
        validator.validate(entity);
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE)) {
            statement.setTimestamp(1, Timestamp.valueOf(entity.getFriendsFrom()));
            statement.setLong(2, entity.getUser1Id());
            statement.setLong(3, entity.getUser2Id());
            int updatedRows = statement.executeUpdate();
            return updatedRows == 0 ? Optional.of(entity) : Optional.empty();
        } catch (SQLException e) {
            throw SqlErrorTranslator.translate(e);
        }
    }

    /**
     * Deletes the friendship with the given pair of user ids, in any order.
     *
     * @param id the pair of user ids
     * @return the deleted friendship
     * @throws IllegalArgumentException        if the pair or one of its ids is null
     * @throws EntityNotFoundException         if the friendship does not exist
     * @throws exceptions.RepositoryException  if the database cannot be accessed
     */
    @Override
    public Friendship delete(Pair<Long, Long> id) {
        requireValidPair(id);
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(DELETE)) {
            setPair(statement, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRow(resultSet);
                }
                throw new EntityNotFoundException("The friendship between " + id.first()
                        + " and " + id.second() + " does not exist.");
            }
        } catch (SQLException e) {
            throw SqlErrorTranslator.translate(e);
        }
    }

    /**
     * Finds the friendship with the given pair of user ids, in any order.
     *
     * @param id the pair of user ids
     * @return the friendship, or an empty Optional if it does not exist
     * @throws IllegalArgumentException        if the pair or one of its ids is null
     * @throws exceptions.RepositoryException  if the database cannot be accessed
     */
    @Override
    public Optional<Friendship> findById(Pair<Long, Long> id) {
        requireValidPair(id);
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_ID)) {
            setPair(statement, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? Optional.of(mapRow(resultSet)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw SqlErrorTranslator.translate(e);
        }
    }

    /**
     * Returns all friendships.
     *
     * @return a new list with all friendships
     * @throws exceptions.RepositoryException if the database cannot be accessed
     */
    @Override
    public List<Friendship> findAll() {
        try (Connection connection = getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_ALL);
             ResultSet resultSet = statement.executeQuery()) {
            List<Friendship> friendships = new ArrayList<>();
            while (resultSet.next()) {
                friendships.add(mapRow(resultSet));
            }
            return friendships;
        } catch (SQLException e) {
            throw SqlErrorTranslator.translate(e);
        }
    }

    /**
     * Opens a new connection to the database.
     *
     * @return the connection
     * @throws SQLException if the connection cannot be opened
     */
    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /**
     * Sets the two user ids of a pair as the first two parameters, the smaller id first.
     *
     * @param statement the statement
     * @param id        the pair of user ids
     * @throws SQLException if a parameter cannot be set
     */
    private void setPair(PreparedStatement statement, Pair<Long, Long> id) throws SQLException {
        statement.setLong(1, Math.min(id.first(), id.second()));
        statement.setLong(2, Math.max(id.first(), id.second()));
    }

    /**
     * Creates a friendship from the current row of a result set.
     *
     * @param resultSet the result set, positioned on a row
     * @return the friendship
     * @throws SQLException if a column cannot be read
     */
    private Friendship mapRow(ResultSet resultSet) throws SQLException {
        return new Friendship(resultSet.getLong("id1"), resultSet.getLong("id2"),
                resultSet.getTimestamp("friends_from").toLocalDateTime());
    }

    /**
     * Checks that a pair of user ids and both of its ids are not null.
     *
     * @param id the pair to check
     * @throws IllegalArgumentException if the pair or one of its ids is null
     */
    private static void requireValidPair(Pair<Long, Long> id) {
        requireNonNull(id, "Id must not be null.");
        requireNonNull(id.first(), "The first user id must not be null.");
        requireNonNull(id.second(), "The second user id must not be null.");
    }

    /**
     * Checks that an argument is not null.
     *
     * @param value   the argument
     * @param message the message of the exception
     * @throws IllegalArgumentException if the argument is null
     */
    private static void requireNonNull(Object value, String message) {
        if (value == null) {
            throw new IllegalArgumentException(message);
        }
    }
}