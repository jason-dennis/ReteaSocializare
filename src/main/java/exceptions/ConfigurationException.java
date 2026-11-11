package exceptions;

/**
 * Thrown when the configuration file is missing, unreadable,
 * or contains a missing or unknown value.
 */
public class ConfigurationException extends AppException {
    public ConfigurationException(String message) {
        super(message);
    }
}