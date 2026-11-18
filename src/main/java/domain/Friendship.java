package domain;
import java.time.LocalDateTime;
/**
 * A friendship between two users.
 * The identifier is the pair of user identifiers, normalized so that the smaller one
 * comes first. This makes the friendship between A and B identical to the one between B and A.
 */
public class Friendship extends Entity<Pair<Long, Long>> {

    /** The date and time when the friendship was created. */
    private final LocalDateTime friendsFrom;

    /**
     * Creates a friendship between two users.
     *
     * @param userId1 the identifier of one user
     * @param userId2 the identifier of the other user
     */
    public Friendship(long userId1, long userId2) {
        setId(new Pair<>(Math.min(userId1, userId2), Math.max(userId1, userId2)));
        friendsFrom = LocalDateTime.now();
    }

    /**
     * Creates a friendship between two users, with a known creation date.
     * Used when a friendship is loaded from a file or from the database.
     *
     * @param userId1     the identifier of one user
     * @param userId2     the identifier of the other user
     * @param friendsFrom the date and time when the friendship was created
     */
    public Friendship(long userId1, long userId2, LocalDateTime friendsFrom) {
        setId(new Pair<>(Math.min(userId1, userId2), Math.max(userId1, userId2)));
        this.friendsFrom = friendsFrom;
    }

    /**
     * Returns the smaller of the two user identifiers.
     *
     * @return the first user identifier
     */
    public Long getUser1Id() {
        return getId().first();
    }

    /**
     * Returns the larger of the two user identifiers.
     *
     * @return the second user identifier
     */
    public Long getUser2Id() {
        return getId().second();
    }

    /**
     * Checks whether the given user is part of this friendship.
     *
     * @param userId the user identifier to check
     * @return true if the user is one of the two friends
     */
    public boolean contains(Long userId) {
        return getUser1Id().equals(userId) || getUser2Id().equals(userId);
    }

    /**
     * Returns the other user of this friendship.
     * The given user is assumed to be part of the friendship.
     *
     * @param userId the identifier of one of the two users
     * @return the identifier of the other user
     */
    public Long getOtherUser(Long userId) {
        return getUser1Id().equals(userId) ? getUser2Id() : getUser1Id();
    }

    /**
     * Returns the date and time when the friendship was created.
     *
     * @return the creation date and time
     */
    public LocalDateTime getFriendsFrom() {
        return friendsFrom;
    }
    /**
     * Returns a readable representation of the friendship.
     *
     * @return the friendship as text
     */
    @Override
    public String toString() {
        return "Friendship{" + getUser1Id() + " - " + getUser2Id() + " : " + getFriendsFrom() + "}";
    }
}