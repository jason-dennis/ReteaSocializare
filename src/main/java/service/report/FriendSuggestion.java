package service.report;

import domain.User;

/**
 * A suggested friend together with the number of common friends (report R3).
 *
 * @param user          the suggested user
 * @param commonFriends the number of friends the suggested user has in common with the current user
 */
public record FriendSuggestion(User user, long commonFriends) {
}