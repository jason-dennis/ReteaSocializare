package repository;

import domain.User;
import exceptions.ValidationException;
import validation.Validator;

/**
 * Stores users in a text file, one per line, in the format: id;username;firstName;lastName
 * A new user saved without an id receives the largest stored id plus one.
 */
public class UserFileRepository extends FileRepository<Long, User> {
    private static final String SEPARATOR = ";";

    /**
     * Creates the repository and loads the users from the file.
     *
     * @param filePath  the path of the file
     * @param validator the validator applied to every user read from the file
     */
    public UserFileRepository(String filePath, Validator<User> validator) {
        super(filePath, validator);
    }

    /**
     * Saves a new user and updates the file.
     * The fields of a line are separated by ';', so the username and the names cannot contain it.
     *
     * @param entity the user to save
     * @throws ValidationException      if the username or a name contains ';'
     * @throws IllegalArgumentException if the user is null
     */
    @Override
    public void save(User entity) {
        if (entity != null && (containsSeparator(entity.getUsername())
                || containsSeparator(entity.getFirstName()) || containsSeparator(entity.getLastName()))) {
            throw new ValidationException("The file storage does not accept ';' in usernames or names.");
        }
        super.save(entity);
    }

    /**
     * Checks whether a text contains the field separator of the file.
     *
     * @param text the text to check
     * @return true if the text is not null and contains ';'
     */
    private static boolean containsSeparator(String text) {
        return text != null && text.contains(SEPARATOR);
    }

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

    /**
     * Converts a line into a user.
     *
     * @param line the line, in the format id;username;firstName;lastName
     * @return the user
     * @throws IllegalArgumentException if the line does not have 4 fields or the id is not a number
     */
    @Override
    protected User lineToEntity(String line) {
        String[] parts = line.split(";");
        if (parts.length != 4) {
            throw new IllegalArgumentException("expected 4 fields, found " + parts.length);
        }
        return new User(Long.parseLong(parts[0]), parts[1], parts[2], parts[3]);
    }

    /**
     * Converts a user into a line.
     *
     * @param user the user
     * @return the line, in the format id;username;firstName;lastName
     */
    @Override
    protected String entityToLine(User user) {
        return user.getId() + ";" + user.getUsername() + ";" + user.getFirstName() + ";" + user.getLastName();
    }
}