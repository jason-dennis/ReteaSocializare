package domain;

/**
 * The status of a friend request.
 */
public enum FriendRequestStatus {
    /** The receiver has not answered yet. */
    PENDING,
    /** The receiver accepted the request; the two users are now friends. */
    APPROVED,
    /** The receiver refused the request. */
    REJECTED
}