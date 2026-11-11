package service;

import domain.Friendship;
import domain.Pair;
import domain.User;
import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;
import repository.Repository;
import service.observer.GraphEventPublisher;
import validation.Validator;

import java.util.List;

/**
 * Handles the operations on friendships.
 * Every change is reported to the event publisher.
 */
public class FriendshipService {
    private final Repository<Pair<Long, Long>, Friendship> friendshipRepository;
    private final Repository<Long, User> userRepository;
    private final Validator<Friendship> friendshipValidator;
    private final GraphEventPublisher publisher;

    /**
     * Creates the friendship service.
     *
     * @param friendshipRepository the repository of friendships
     * @param userRepository       the repository of users, used to check that users exist
     * @param friendshipValidator  the validator for friendships
     * @param publisher            the publisher used to report changes
     */
    public FriendshipService(Repository<Pair<Long, Long>, Friendship> friendshipRepository,
                             Repository<Long, User> userRepository,
                             Validator<Friendship> friendshipValidator,
                             GraphEventPublisher publisher) {
        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
        this.friendshipValidator = friendshipValidator;
        this.publisher = publisher;
        ensureFriendshipsAreConsistent();
    }

    /**
     * Checks that every stored friendship refers to existing users.
     * Used at startup, so the application never runs with inconsistent data.
     *
     * @throws EntityNotFoundException if a friendship refers to a user that does not exist
     */
    private void ensureFriendshipsAreConsistent() {
        friendshipRepository.findAll().stream()
                .filter(friendship -> userRepository.findById(friendship.getUser1Id()).isEmpty()
                        || userRepository.findById(friendship.getUser2Id()).isEmpty())
                .findFirst()
                .ifPresent(friendship -> {
                    throw new EntityNotFoundException("Friendship " + friendship.getUser1Id() + " - "
                            + friendship.getUser2Id() + " refers to a user that does not exist.");
                });
    }

    /**
     * Adds a friendship between two users.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     * @throws exceptions.ValidationException if a user would be friends with themselves
     * @throws EntityNotFoundException        if one of the users does not exist
     * @throws DuplicateEntityException       if the users are already friends
     */
    public void addFriendship(long userId1, long userId2) {
        Friendship friendship = new Friendship(userId1, userId2);
        friendshipValidator.validate(friendship);
        ensureUserExists(userId1);
        ensureUserExists(userId2);
        if (friendshipRepository.findById(friendship.getId()).isPresent()) {
            throw new DuplicateEntityException("Users " + userId1 + " and " + userId2 + " are already friends.");
        }
        friendshipRepository.save(friendship);
        publisher.notifyFriendshipAdded(friendship.getUser1Id(), friendship.getUser2Id());
    }

    /**
     * Deletes the friendship between two users.
     * The order of the two ids does not matter.
     *
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     * @return the deleted friendship
     * @throws EntityNotFoundException if the users are not friends
     */
    public Friendship removeFriendship(long userId1, long userId2) {
        Pair<Long, Long> id = new Friendship(userId1, userId2).getId();
        if (friendshipRepository.findById(id).isEmpty()) {
            throw new EntityNotFoundException("Users " + userId1 + " and " + userId2 + " are not friends.");
        }
        Friendship removed = friendshipRepository.delete(id);
        publisher.notifyFriendshipRemoved(removed.getUser1Id(), removed.getUser2Id());
        return removed;
    }

    /**
     * Returns all friendships.
     *
     * @return the list of friendships
     */
    public List<Friendship> getAllFriendships() {
        return friendshipRepository.findAll();
    }

    /**
     * Checks that a user exists.
     *
     * @param userId the id of the user
     * @throws EntityNotFoundException if no user has the given id
     */
    private void ensureUserExists(long userId) {
        if (userRepository.findById(userId).isEmpty()) {
            throw new EntityNotFoundException("User with id " + userId + " does not exist.");
        }
    }
}