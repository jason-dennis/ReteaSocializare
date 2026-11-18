package validation;

import domain.User;
import exceptions.ValidationException;

/**
 * Validates users: the username must have at least 3 characters and contain only
 * lowercase letters and digits, and the first and last names must not be empty.
 * Names may contain any characters; they are stored as plain text.
 * The id is not checked, because a new user receives it from the storage when it is saved.
 */
public class UserValidator implements Validator<User> {
    private static final int MIN_USERNAME_LENGTH = 3;
    private static final String USERNAME_PATTERN = "[a-z0-9]+";

    /**
     * Checks whether the given user is valid.
     * All errors are collected and reported together.
     *
     * @param user the user to validate
     * @throws ValidationException if the user is invalid
     */
    @Override
    public void validate(User user) {
        if (user == null) {
            throw new ValidationException("User must not be null.");
        }

        StringBuilder errors = new StringBuilder();

        if (isBlank(user.getUsername())) {
            errors.append("Username must not be empty.\n");
        } else {
            if (user.getUsername().length() < MIN_USERNAME_LENGTH) {
                errors.append("Username must have at least " + MIN_USERNAME_LENGTH + " characters.\n");
            }
            if (!user.getUsername().matches(USERNAME_PATTERN)) {
                errors.append("Username must contain only lowercase letters and digits.\n");
            }
        }
        if (isBlank(user.getFirstName())) {
            errors.append("First name must not be empty.\n");
        }
        if (isBlank(user.getLastName())) {
            errors.append("Last name must not be empty.\n");
        }

        if (!errors.isEmpty()) {
            throw new ValidationException(errors.toString().trim());
        }
    }

    /**
     * Checks whether a text is null or contains only whitespace.
     *
     * @param text the text to check
     * @return true if the text is null or blank
     */
    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}