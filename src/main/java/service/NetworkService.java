package service;

import domain.Friendship;
import domain.Pair;
import domain.User;
import repository.Repository;
import service.observer.GraphChangeListener;
import service.strategy.CommunityStrategy;
import service.strategy.StrategyFactory;
import service.strategy.StrategyFactory.StrategyType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Answers questions about the network as a whole, such as communities.
 * It listens for graph changes and forwards them to the current strategy.
 * It only reads from the repositories and never modifies them.
 */
public class NetworkService implements GraphChangeListener {
    private final Repository<Long, User> userRepository;
    private final Repository<Pair<Long, Long>, Friendship> friendshipRepository;
    private CommunityStrategy strategy;

    /**
     * Creates the network service with the given initial strategy.
     *
     * @param userRepository       the repository of users
     * @param friendshipRepository the repository of friendships
     * @param initialStrategy      the type of strategy to start with
     */
    public NetworkService(Repository<Long, User> userRepository,
                          Repository<Pair<Long, Long>, Friendship> friendshipRepository,
                          StrategyType initialStrategy) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        changeStrategy(initialStrategy);
    }

    /**
     * Replaces the current strategy with a new one, built from the existing data.
     *
     * @param type the type of the new strategy
     */
    public void changeStrategy(StrategyType type) {
        CommunityStrategy newStrategy = StrategyFactory.create(type);
        newStrategy.initialize(userRepository.findAll(), friendshipRepository.findAll());
        this.strategy = newStrategy;
    }

    /**
     * Returns the number of communities in the network.
     *
     * @return the number of connected components
     */
    public int countCommunities() {
        return strategy.countCommunities();
    }

    /**
     * Returns the users of the community with the longest simple path.
     *
     * @return the users of the most sociable community, or an empty list if there are no users
     */
    public List<User> mostSociableCommunity() {
        return toUsers(strategy.mostSociableCommunity());
    }

    /**
     * Forwards the event to the current strategy.
     *
     * @param userId the id of the added user
     */
    @Override
    public void onUserAdded(Long userId) {
        strategy.onUserAdded(userId);
    }

    /**
     * Forwards the event to the current strategy.
     *
     * @param userId the id of the removed user
     */
    @Override
    public void onUserRemoved(Long userId) {
        strategy.onUserRemoved(userId);
    }

    /**
     * Forwards the event to the current strategy.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    @Override
    public void onFriendshipAdded(Long userId1, Long userId2) {
        strategy.onFriendshipAdded(userId1, userId2);
    }

    /**
     * Forwards the event to the current strategy.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     */
    @Override
    public void onFriendshipRemoved(Long userId1, Long userId2) {
        strategy.onFriendshipRemoved(userId1, userId2);
    }

    /**
     * Returns all communities in the network, each as a list of users.
     *
     * @return the list of communities
     */
    public List<List<User>> getCommunities() {
        return strategy.getCommunities().stream()
                .map(this::toUsers)
                .collect(Collectors.toList());
    }

    /**
     * Converts a collection of user ids into the corresponding users.
     * Ids that no longer exist in the repository are skipped.
     *
     * @param ids the user ids
     * @return the list of users found for the given ids
     */
    private List<User> toUsers(Collection<Long> ids) {
        return ids.stream()
                .map(userRepository::findById)
                .flatMap(Optional::stream)
                .collect(Collectors.toList());
    }
}