package repository;

import exceptions.RepositoryException;

import java.sql.SQLException;

/**
 * Translates database errors into repository exceptions with clear messages.
 * The message is chosen from the SQLState of the original exception,
 * which is kept as the cause.
 */
public final class SqlErrorTranslator {

    /**
     * Prevents instantiation; the class only has static methods.
     */
    private SqlErrorTranslator() {
    }

    /**
     * Wraps a SQL exception into a repository exception with a message
     * that can be shown to the user.
     *
     * @param e the original SQL exception
     * @return the repository exception, with the SQL exception as its cause
     */
    public static RepositoryException translate(SQLException e) {
        String state = e.getSQLState();
        if (state == null) {
            return new RepositoryException("Database error: " + e.getMessage(), e);
        }
        if (state.startsWith("08")) {
            return new RepositoryException("Cannot connect to the database. Is the server running?", e);
        }
        String message = switch (state) {
            case "28P01" -> "Wrong database user or password.";
            case "3D000" -> "The database does not exist.";
            case "23505" -> "This record already exists.";
            case "23503" -> "The referenced user does not exist.";
            case "23514" -> "The data violates a database rule.";
            default -> "Database error: " + e.getMessage();
        };
        return new RepositoryException(message, e);
    }
}