package service;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.Friendship;
import domain.Pair;
import domain.User;
import exceptions.EntityNotFoundException;
import exceptions.ValidationException;
import repository.Repository;
import service.report.ActivityEntry;
import service.report.ActivityType;
import service.report.FriendSuggestion;
import service.report.MonthlyCount;
import service.report.StatusCount;
import service.report.UserStat;
import service.report.UserStatistics;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Computes the reports of the social network from the existing data.
 * Every report is computed on demand, with streams, and returned as a list of records.
 * The friendships are loaded once per report and grouped in memory,
 * instead of reading the friends of every user separately.
 */
public class ReportService {
    /** Orders users by last name, then first name, then username, ignoring case. */
    private static final Comparator<User> BY_NAME = Comparator
            .comparing(User::getLastName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(User::getFirstName, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(User::getUsername, String.CASE_INSENSITIVE_ORDER);

    private final Repository<Long, User> userRepository;
    private final Repository<Pair<Long, Long>, Friendship> friendshipRepository;
    private final Repository<Long, FriendRequest> requestRepository;

    /**
     * Creates the report service.
     *
     * @param userRepository       the repository of users
     * @param friendshipRepository the repository of friendships
     * @param requestRepository    the repository of friend requests
     */
    public ReportService(Repository<Long, User> userRepository,
                         Repository<Pair<Long, Long>, Friendship> friendshipRepository,
                         Repository<Long, FriendRequest> requestRepository) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.requestRepository = requestRepository;
    }

    /**
     * R1. Returns the friendships created and the requests sent or received by a user
     * between two dates (both included), in chronological order.
     *
     * @param userId the id of the user
     * @param from   the first day of the period
     * @param to     the last day of the period
     * @return the activity of the user in the period; empty if there was none
     * @throws IllegalArgumentException       if the user id is null
     * @throws ValidationException            if a date is missing or the period starts after it ends
     * @throws EntityNotFoundException        if the user does not exist
     * @throws exceptions.RepositoryException if the storage cannot be read
     */
    public List<ActivityEntry> activityInPeriod(Long userId, LocalDate from, LocalDate to) {
        checkUserId(userId);
        checkPeriod(from, to);
        Map<Long, User> usersById = usersById();
        ensureUserExists(usersById, userId);
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();

        Stream<ActivityEntry> friendships = friendshipRepository.findAll().stream()
                .filter(friendship -> friendship.contains(userId))
                .filter(friendship -> isInPeriod(friendship.getFriendsFrom(), start, end))
                .map(friendship -> new ActivityEntry(friendship.getFriendsFrom(), ActivityType.FRIENDSHIP_CREATED,
                        usersById.get(friendship.getOtherUser(userId)), null));

        Stream<ActivityEntry> requests = requestRepository.findAll().stream()
                .filter(request -> involves(request, userId))
                .filter(request -> isInPeriod(request.getDate(), start, end))
                .map(request -> toActivityEntry(request, userId));

        return Stream.concat(friendships, requests)
                .sorted(Comparator.comparing(ActivityEntry::date))
                .collect(Collectors.toList());
    }

    /**
     * R2. Returns the first n users with the most friends.
     * Users with the same number of friends are ordered by name.
     *
     * @param n the number of users to return
     * @return at most n users with their number of friends, the user with the most friends first
     * @throws ValidationException            if n is not positive
     * @throws exceptions.RepositoryException if the storage cannot be read
     */
    public List<UserStat> topUsersByFriends(int n) {
        if (n <= 0) {
            throw new ValidationException("N must be a positive number.");
        }
        Map<Long, Set<Long>> friendsByUser = friendsByUser();
        return userRepository.findAll().stream()
                .map(user -> new UserStat(user, friendsByUser.getOrDefault(user.getId(), Set.of()).size()))
                .sorted(Comparator.comparingLong(UserStat::friendCount).reversed()
                        .thenComparing(UserStat::user, BY_NAME))
                .limit(n)
                .collect(Collectors.toList());
    }

    /**
     * R3. Returns the friends of the friends of a user who are not already friends with the user,
     * ordered by the number of common friends, the most first. Equal numbers are ordered by name.
     *
     * @param userId the id of the user
     * @return the suggested friends with the number of common friends; empty if there are none
     * @throws IllegalArgumentException       if the user id is null
     * @throws EntityNotFoundException        if the user does not exist
     * @throws exceptions.RepositoryException if the storage cannot be read
     */
    public List<FriendSuggestion> friendSuggestions(Long userId) {
        checkUserId(userId);
        Map<Long, User> usersById = usersById();
        ensureUserExists(usersById, userId);
        Map<Long, Set<Long>> friendsByUser = friendsByUser();
        Set<Long> friends = friendsByUser.getOrDefault(userId, Set.of());

        return friends.stream()
                .flatMap(friendId -> friendsByUser.getOrDefault(friendId, Set.of()).stream())
                .filter(candidateId -> !candidateId.equals(userId) && !friends.contains(candidateId))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .map(entry -> new FriendSuggestion(usersById.get(entry.getKey()), entry.getValue()))
                .sorted(Comparator.comparingLong(FriendSuggestion::commonFriends).reversed()
                        .thenComparing(FriendSuggestion::user, BY_NAME))
                .collect(Collectors.toList());
    }

    /**
     * R4. Returns the number of requests sent or received by a user for every status
     * and the number of new friendships of the user for every month.
     *
     * @param userId the id of the user
     * @return the statistics of the user; every status is present, even with 0 requests
     * @throws IllegalArgumentException       if the user id is null
     * @throws EntityNotFoundException        if the user does not exist
     * @throws exceptions.RepositoryException if the storage cannot be read
     */
    public UserStatistics statistics(Long userId) {
        checkUserId(userId);
        if (userRepository.findById(userId).isEmpty()) {
            throw new EntityNotFoundException("No user with id " + userId + " exists.");
        }

        Map<FriendRequestStatus, Long> countByStatus = requestRepository.findAll().stream()
                .filter(request -> involves(request, userId))
                .collect(Collectors.groupingBy(FriendRequest::getStatus,
                        () -> new EnumMap<>(FriendRequestStatus.class), Collectors.counting()));
        List<StatusCount> requestsByStatus = Arrays.stream(FriendRequestStatus.values())
                .map(status -> new StatusCount(status, countByStatus.getOrDefault(status, 0L)))
                .collect(Collectors.toList());

        List<MonthlyCount> friendshipsByMonth = friendshipRepository.findAll().stream()
                .filter(friendship -> friendship.contains(userId))
                .collect(Collectors.groupingBy(friendship -> YearMonth.from(friendship.getFriendsFrom()),
                        TreeMap::new, Collectors.counting()))
                .entrySet().stream()
                .map(entry -> new MonthlyCount(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());

        return new UserStatistics(requestsByStatus, friendshipsByMonth);
    }

    /**
     * Loads all friendships once and groups them by user.
     *
     * @return for every user with at least one friend, the ids of their friends
     */
    private Map<Long, Set<Long>> friendsByUser() {
        return friendshipRepository.findAll().stream()
                .flatMap(friendship -> Stream.of(
                        new Pair<>(friendship.getUser1Id(), friendship.getUser2Id()),
                        new Pair<>(friendship.getUser2Id(), friendship.getUser1Id())))
                .collect(Collectors.groupingBy(Pair::first,
                        Collectors.mapping(Pair::second, Collectors.toSet())));
    }

    /**
     * Loads all users once and indexes them by id.
     *
     * @return the users, by id
     */
    private Map<Long, User> usersById() {
        return userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    /**
     * Converts a request into an activity entry, seen from the given user.
     *
     * @param request the request, sent or received by the user
     * @param userId  the id of the user
     * @return the activity entry
     */
    private static ActivityEntry toActivityEntry(FriendRequest request, Long userId) {
        boolean sent = request.getFrom().getId().equals(userId);
        return new ActivityEntry(request.getDate(),
                sent ? ActivityType.REQUEST_SENT : ActivityType.REQUEST_RECEIVED,
                sent ? request.getTo() : request.getFrom(),
                request.getStatus());
    }

    /**
     * Checks whether a user sent or received a request.
     *
     * @param request the request
     * @param userId  the id of the user
     * @return true if the user is the sender or the receiver
     */
    private static boolean involves(FriendRequest request, Long userId) {
        return request.getFrom().getId().equals(userId) || request.getTo().getId().equals(userId);
    }

    /**
     * Checks whether a moment is in the period [start, end).
     *
     * @param moment the moment to check
     * @param start  the start of the period, included
     * @param end    the end of the period, excluded
     * @return true if the moment is in the period
     */
    private static boolean isInPeriod(LocalDateTime moment, LocalDateTime start, LocalDateTime end) {
        return !moment.isBefore(start) && moment.isBefore(end);
    }

    /**
     * Checks that a user id is given.
     *
     * @param userId the user id
     * @throws IllegalArgumentException if the id is null
     */
    private static void checkUserId(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User id must not be null.");
        }
    }

    /**
     * Checks that a period is valid.
     *
     * @param from the first day of the period
     * @param to   the last day of the period
     * @throws ValidationException if a date is missing or the first day comes after the last day
     */
    private static void checkPeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            throw new ValidationException("Choose both the start and the end date of the period.");
        }
        if (from.isAfter(to)) {
            throw new ValidationException("The start date must not be after the end date.");
        }
    }

    /**
     * Checks that a user exists.
     *
     * @param usersById the users, by id
     * @param userId    the id of the user
     * @throws EntityNotFoundException if no user has the given id
     */
    private static void ensureUserExists(Map<Long, User> usersById, Long userId) {
        if (!usersById.containsKey(userId)) {
            throw new EntityNotFoundException("No user with id " + userId + " exists.");
        }
    }
}