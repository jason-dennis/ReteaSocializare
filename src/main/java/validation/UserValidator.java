package validation;

import domain.User;
import exceptions.ValidationException;

/**
 * Validates users: the identifier must exist, the username must have
 * at least 3 characters, and the first and last names must contain only letters.
 */
public class UserValidator implements Validator<User> {
    private static final int MIN_USERNAME_LENGTH = 3;
    private static final String LETTERS_ONLY = "\\p{L}+";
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

        if (user.getId() == null) {
            errors.append("Id must not be null.\n");
        }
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
        if (isBlank(user.getFirstName()) || !user.getFirstName().matches(LETTERS_ONLY)) {
            errors.append("First name must contain only letters.\n");
        }
        if (isBlank(user.getLastName()) || !user.getLastName().matches(LETTERS_ONLY)) {
            errors.append("Last name must contain only letters.\n");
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