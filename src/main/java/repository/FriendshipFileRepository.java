package repository;

import domain.Friendship;
import domain.Pair;
import validation.Validator;

import java.time.LocalDateTime;

/**
 * Stores friendships in a text file, one per line, in the format: userId1;userId2
 */
public class FriendshipFileRepository extends FileRepository<Pair<Long, Long>, Friendship> {

    /**
     * Creates the repository and loads the friendships from the file.
     *
     * @param filePath the path of the file
     */
    /**
     * Creates the repository and loads the friendships from the file.
     *
     * @param filePath  the path of the file
     * @param validator the validator applied to every friendship read from the file
     */
    public FriendshipFileRepository(String filePath, Validator<Friendship> validator) {
        super(filePath, validator);
    }

    /**
     * Converts a line into a friendship.
     *
     * @param line the line, in the format userId1;userId2;date
     * @return the friendship
     * @throws IllegalArgumentException if the line does not have 3 fields or an id is not a number
     * @throws java.time.format.DateTimeParseException if the date is not valid
     */
    @Override
    protected Friendship lineToEntity(String line) {
        String[] parts = line.split(";");
        if (parts.length != 3) {
            throw new IllegalArgumentException("expected 3 fields, found " + parts.length);
        }
        return new Friendship(Long.parseLong(parts[0]), Long.parseLong(parts[1]), LocalDateTime.parse(parts[2]));
    }

    /**
     * Converts a friendship into a line.
     *
     * @param friendship the friendship
     * @return the line, in the format userId1;userId2
     */
    @Override
    protected String entityToLine(Friendship friendship) {
        return friendship.getUser1Id() + ";" + friendship.getUser2Id() + ";" + friendship.getFriendsFrom();
    }
}