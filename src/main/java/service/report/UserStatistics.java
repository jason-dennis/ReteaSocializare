package service.report;

import java.util.List;

/**
 * The statistics of a user (report R4).
 *
 * @param requestsByStatus   the number of requests sent or received by the user, for every status
 * @param friendshipsByMonth the number of new friendships of the user, for every month that has at least one,
 *                           in chronological order
 */
public record UserStatistics(List<StatusCount> requestsByStatus, List<MonthlyCount> friendshipsByMonth) {

    /**
     * Checks whether the statistics contain no data at all.
     *
     * @return true if the user has no requests and no friendships
     */
    public boolean isEmpty() {
        return friendshipsByMonth.isEmpty()
                && requestsByStatus.stream().allMatch(statusCount -> statusCount.count() == 0);
    }
}