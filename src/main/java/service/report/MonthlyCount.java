package service.report;

import java.time.YearMonth;

/**
 * The number of new friendships created in a month (report R4).
 *
 * @param month the month
 * @param count the number of friendships created in that month
 */
public record MonthlyCount(YearMonth month, long count) {
}