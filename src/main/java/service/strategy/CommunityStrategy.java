package service.strategy;

import domain.Friendship;
import domain.User;
import service.observer.GraphChangeListener;

import java.util.List;
import java.util.Set;

/**
 * A way of finding the communities (connected components) of the social network.
 * The strategy keeps its own view of the graph, updated through the listener methods.
 */
public interface CommunityStrategy extends GraphChangeListener {

    /**
     * Rebuilds the strategy's view of the graph from the existing data.
     *
     * @param users       all users of the network
     * @param friendships all friendships of the network
     */
    void initialize(List<User> users, List<Friendship> friendships);

    /**
     * Returns the number of communities.
     *
     * @return the number of connected components
     */
    int countCommunities();

    /**
     * Returns the community with the longest simple path.
     *
     * @return the ids of the users in that community, or an empty set if there are no users
     */
    Set<Long> mostSociableCommunity();

    /**
     * Returns all communities.
     *
     * @return the list of communities, each as a set of user ids
     */
    List<Set<Long>> getCommunities();
}