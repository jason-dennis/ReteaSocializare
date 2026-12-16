package service.report;

import domain.FriendRequestStatus;

/**
 * The number of friend requests that have a given status (report R4).
 *
 * @param status the status
 * @param count  the number of requests with this status
 */
public record StatusCount(FriendRequestStatus status, long count) {
}