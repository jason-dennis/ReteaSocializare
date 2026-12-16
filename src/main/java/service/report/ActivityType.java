package service.report;

/**
 * The kind of an entry in the activity history of a user.
 */
public enum ActivityType {
    /** A friendship of the user was created. */
    FRIENDSHIP_CREATED,
    /** The user sent a friend request. */
    REQUEST_SENT,
    /** The user received a friend request. */
    REQUEST_RECEIVED
}