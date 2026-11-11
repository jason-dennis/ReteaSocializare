package repository;

import domain.User;
import validation.Validator;

/**
 * Stores users in a text file, one per line, in the format: id;username;firstName;lastName
 */
public class UserFileRepository extends FileRepository<Long, User> {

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