package service.report;

import domain.User;

/**
 * A user together with their number of friends (report R2).
 *
 * @param user        the user
 * @param friendCount the number of friends of the user
 */
public record UserStat(User user, long friendCount) {
}