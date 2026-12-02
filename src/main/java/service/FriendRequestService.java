package service;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.User;
import exceptions.EntityNotFoundException;
import exceptions.ValidationException;
import repository.Repository;
import util.observer.AbstractObservable;
import util.observer.ChangeEventType;
import util.observer.EntityChangeEvent;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Handles friend requests: sending, approving and rejecting them.
 * A friendship is created only when the receiver approves a request.
 * Observers are notified after every change.
 */
public class FriendRequestService extends AbstractObservable<EntityChangeEvent> {
    private final Repository<Long, FriendRequest> requestRepository;
    private final Repository<Long, User> userRepository;
    private final FriendshipService friendshipService;

    /**
     * Creates the friend request service.
     *
     * @param requestRepository    the repository of friend requests
     * @param userRepository       the repository of users
     * @param friendshipService    the friendship service, used to check and add friendships
     */
    public FriendRequestService(Repository<Long, FriendRequest> requestRepository,
                                Repository<Long, User> userRepository,
                                FriendshipService friendshipService) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.friendshipService = friendshipService;
    }

    /**
     * Sends a friend request from a user to the user with the given username.
     *
     * @param fromId     the id of the sender
     * @param toUsername the username of the receiver
     * @throws IllegalArgumentException       if the sender id or the username is missing
     * @throws EntityNotFoundException        if the sender or the receiver does not exist
     * @throws ValidationException            if the request is sent to oneself, to an existing friend,
     *                                        or a pending request already exists between the two users
     * @throws exceptions.RepositoryException if the database cannot be accessed
     */
    public void sendRequest(Long fromId, String toUsername) {
        if (fromId == null || toUsername == null || toUsername.isBlank()) {
            throw new IllegalArgumentException("The sender and the username of the receiver must be given.");
        }
        User from = userRepository.findById(fromId)
                .orElseThrow(() -> new EntityNotFoundException("No user with id " + fromId + " exists."));
        String username = toUsername.trim();
        User to = userRepository.findAll(user -> user.getUsername().equalsIgnoreCase(username)).stream()
                .findFirst()
                .orElseThrow(() -> new EntityNotFoundException("No user with username '" + username + "' exists."));

        Long toId = to.getId();
        if (fromId.equals(toId)) {
            throw new ValidationException("You cannot send a friend request to yourself.");
        }
        if (friendshipService.getAllFriendships().stream()
                .anyMatch(friendship -> friendship.contains(fromId) && friendship.contains(toId))) {
            throw new ValidationException(from.getUsername() + " and " + to.getUsername() + " are already friends.");
        }
        if (!requestRepository.findAll(request -> request.getStatus() == FriendRequestStatus.PENDING
                && isBetween(request, fromId, toId)).isEmpty()) {
            throw new ValidationException("There is already a pending request between "
                    + from.getUsername() + " and " + to.getUsername() + ".");
        }

        requestRepository.save(new FriendRequest(null, from, to, FriendRequestStatus.PENDING, LocalDateTime.now()));
        notifyObservers(new EntityChangeEvent(ChangeEventType.ADD));
    }

    /**
     * Approves a pending friend request and saves the friendship.
     *
     * @param requestId   the id of the request
     * @param responderId the id of the user who answers
     * @throws IllegalArgumentException       if an id is null
     * @throws EntityNotFoundException        if the request does not exist
     * @throws ValidationException            if the responder is not the receiver
     *                                        or the request was already answered
     * @throws exceptions.RepositoryException if the database cannot be accessed
     */
    public void approve(Long requestId, Long responderId) {
        respond(requestId, responderId, FriendRequestStatus.APPROVED);
    }

    /**
     * Rejects a pending friend request.
     *
     * @param requestId   the id of the request
     * @param responderId the id of the user who answers
     * @throws IllegalArgumentException       if an id is null
     * @throws EntityNotFoundException        if the request does not exist
     * @throws ValidationException            if the responder is not the receiver
     *                                        or the request was already answered
     * @throws exceptions.RepositoryException if the database cannot be accessed
     */
    public void reject(Long requestId, Long responderId) {
        respond(requestId, responderId, FriendRequestStatus.REJECTED);
    }

    /**
     * Returns all requests received by a user, whatever their status.
     *
     * @param userId the id of the receiver
     * @return the requests received by the user
     * @throws IllegalArgumentException       if the id is null
     * @throws exceptions.RepositoryException if the database cannot be accessed
     */
    public List<FriendRequest> findReceivedRequests(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User id must not be null.");
        }
        return requestRepository.findAll(request -> request.getTo().getId().equals(userId));
    }

    /**
     * Answers a pending request. The friendship is saved before the status changes,
     * so a failure leaves the request pending.
     *
     * @param requestId   the id of the request
     * @param responderId the id of the user who answers
     * @param newStatus   APPROVED or REJECTED
     */
    private void respond(Long requestId, Long responderId, FriendRequestStatus newStatus) {
        if (requestId == null || responderId == null) {
            throw new IllegalArgumentException("Request id and responder id must not be null.");
        }
        FriendRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new EntityNotFoundException("No friend request with id " + requestId + " exists."));
        if (!request.getTo().getId().equals(responderId)) {
            throw new ValidationException("Only the receiver can answer this request.");
        }
        if (request.getStatus() != FriendRequestStatus.PENDING) {
            throw new ValidationException("This request was already answered.");
        }

        if (newStatus == FriendRequestStatus.APPROVED) {
            friendshipService.addFriendship(request.getFrom().getId(), request.getTo().getId());
        }
        request.setStatus(newStatus);
        requestRepository.update(request);
        notifyObservers(new EntityChangeEvent(ChangeEventType.UPDATE));
    }

    /**
     * Checks whether a request is between two users, in either direction.
     *
     * @param request the request
     * @param userId1 the id of one user
     * @param userId2 the id of the other user
     * @return true if the request goes from one of the users to the other
     */
    private static boolean isBetween(FriendRequest request, Long userId1, Long userId2) {
        Long from = request.getFrom().getId();
        Long to = request.getTo().getId();
        return (from.equals(userId1) && to.equals(userId2)) || (from.equals(userId2) && to.equals(userId1));
    }
}