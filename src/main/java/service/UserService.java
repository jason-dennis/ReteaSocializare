package service;

import domain.Friendship;
import domain.Pair;
import domain.User;
import exceptions.DuplicateEntityException;
import exceptions.EntityNotFoundException;
import repository.Repository;
import service.observer.GraphEventPublisher;
import validation.Validator;

import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Handles the operations on users.
 * User ids are generated automatically (1, 2, 3, ...) and are never reused.
 * Deleting a user also deletes all of their friendships.
 * Every change is reported to the event publisher.
 */
public class UserService {
    private final Repository<Long, User> userRepository;
    private final Repository<Pair<Long, Long>, Friendship> friendshipRepository;
    private final Validator<User> userValidator;
    private final GraphEventPublisher publisher;
    private long nextId;

    /**
     * Creates the user service.
     * The id generator continues from the largest id already stored.
     *
     * @param userRepository       the repository of users
     * @param friendshipRepository the repository of friendships, used when deleting a user
     * @param userValidator        the validator for users
     * @param publisher            the publisher used to report changes
     */
    public UserService(Repository<Long, User> userRepository,
                       Repository<Pair<Long, Long>, Friendship> friendshipRepository,
                       Validator<User> userValidator,
                       GraphEventPublisher publisher) {
        this.userRepository = userRepository;
        this.friendshipRepository = friendshipRepository;
        this.userValidator = userValidator;
        this.publisher = publisher;
        this.nextId = userRepository.findAll().stream()
                .mapToLong(User::getId)
                .max()
                .orElse(0) + 1;
    }

    /**
     * Adds a new user with an automatically generated id.
     * The id is consumed only if the user is added successfully.
     *
     * @param username  the username, which must be unique
     * @param firstName the first name
     * @param lastName  the last name
     * @return the id given to the new user
     * @throws exceptions.ValidationException if the user data is invalid
     * @throws DuplicateEntityException       if the username is already used
     */
    public Long addUser(String username, String firstName, String lastName) {
        User user = new User(nextId, username, firstName, lastName);
        userValidator.validate(user);
        if (usernameExists(username)) {
            throw new DuplicateEntityException("Username '" + username + "' is already taken.");
        }
        userRepository.save(user);
        nextId++;
        publisher.notifyUserAdded(user.getId());
        return user.getId();
    }

    /**
     * Deletes a user and all of their friendships.
     * Each removed friendship is reported before the user itself.
     *
     * @param id the id of the user to delete
     * @return the deleted user
     * @throws EntityNotFoundException if no user has the given id
     */
    public User removeUser(Long id) {
        if (userRepository.findById(id).isEmpty()) {
            throw new EntityNotFoundException("User with id " + id + " does not exist.");
        }
        List<Friendship> friendshipsToRemove = friendshipRepository.findAll().stream()
                .filter(friendship -> friendship.contains(id))
                .collect(Collectors.toList());
        friendshipsToRemove.forEach(friendship -> {
            friendshipRepository.delete(friendship.getId());
            publisher.notifyFriendshipRemoved(friendship.getUser1Id(), friendship.getUser2Id());
        });
        User removed = userRepository.delete(id);
        publisher.notifyUserRemoved(id);
        return removed;
    }
    /**
     * Finds a user by username.
     *
     * @param username the username to search for
     * @return the user with that username
     * @throws EntityNotFoundException if no user has the given username
     */
    public User findByUsername(String username) {
        return userRepository.findAll().stream()
                .filter(user -> user.getUsername().equals(username))
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("User '" + username + "' does not exist."));
    }

    /**
     * Returns all users.
     *
     * @return the list of users
     */
    public List<User> getAllUsers() {
        return userRepository.findAll().stream()
                .sorted(Comparator.comparing(User::getUsername))
                .collect(Collectors.toList());
    }

    /**
     * Checks whether a username is already used, ignoring letter case.
     *
     * @param username the username to check
     * @return true if another user has the same username
     */
    private boolean usernameExists(String username) {
        return userRepository.findAll().stream()
                .map(User::getUsername)
                .anyMatch(username::equalsIgnoreCase);
    }

    /**
     * Returns all users that satisfy the given search criteria, sorted by
     * last name and then by first name.
     * The filtering is delegated to the repository, so new criteria
     * can be added without changing this service.
     *
     * @param filter the predicate a user must satisfy to be included in the result
     * @return a sorted list with all users matching the filter; empty if none match
     */
    public List<User> findUsers(Predicate<User> filter) {
        return userRepository.findAll(filter).stream()
                .sorted(Comparator.comparing(UserService::fullName))
                .collect(Collectors.toList());
    }
    /**
     * Builds the full name of a user, last name first, used as the sorting key.
     *
     * @param user the user
     * @return the last name followed by the first name, separated by a space
     */
    private static String fullName(User user) {
        return user.getLastName() + " " + user.getFirstName();
    }
}