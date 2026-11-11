package exceptions;

/**
 * Thrown when data cannot be read from or written to the storage.
 * The original exception is kept as the cause (exception chaining).
 */
public class RepositoryException extends AppException {

    /**
     * Creates the exception with a message and the original cause.
     *
     * @param message the description of the error
     * @param cause   the original exception
     */
    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}