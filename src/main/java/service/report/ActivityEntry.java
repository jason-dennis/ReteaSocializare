package service.report;

import domain.FriendRequestStatus;
import domain.User;

import java.time.LocalDateTime;

/**
 * One entry in the activity history of a user (report R1).
 *
 * @param date      the date and time of the activity
 * @param type      what happened
 * @param otherUser the other user involved: the new friend, the receiver or the sender of the request
 * @param status    the status of the request, or null for a created friendship
 */
public record ActivityEntry(LocalDateTime date, ActivityType type, User otherUser, FriendRequestStatus status) {
}