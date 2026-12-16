package service;

import domain.FriendRequest;
import domain.FriendRequestStatus;
import domain.Friendship;
import domain.Pair;
import domain.User;
import exceptions.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import repository.Repository;
import service.observer.GraphEventPublisher;
import validation.FriendshipValidator;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link FriendRequestService}.
 * All repositories are Mockito mocks, so the database is never used.
 */
@ExtendWith(MockitoExtension.class)
class FriendRequestServiceTest {
    @Mock
    private Repository<Long, FriendRequest> requestRepository;
    @Mock
    private Repository<Long, User> userRepository;
    @Mock
    private Repository<Pair<Long, Long>, Friendship> friendshipRepository;

    private final User ana = new User(1L, "ana1", "Ana", "Pop");
    private final User bob = new User(2L, "bob2", "Bob", "Ionescu");

    private FriendRequestService requestService;

    /**
     * Builds the service under test on top of the mocked repositories.
     */
    @BeforeEach
    void setUp() {
        FriendshipService friendshipService = new FriendshipService(friendshipRepository, userRepository,
                new FriendshipValidator(), new GraphEventPublisher());
        requestService = new FriendRequestService(requestRepository, userRepository, friendshipService);
    }

    /**
     * Makes the mocked user repository hold the given users.
     * The filtered findAll is the real default method, so it filters the stubbed list.
     *
     * @param users the users in the repository
     */
    private void givenUsers(User... users) {
        when(userRepository.findAll()).thenReturn(List.of(users));
        when(userRepository.findAll(any())).thenCallRealMethod();
    }

    /**
     * Makes the mocked request repository hold the given requests.
     * The filtered findAll is the real default method, so it filters the stubbed list.
     *
     * @param requests the requests in the repository
     */
    private void givenRequests(FriendRequest... requests) {
        when(requestRepository.findAll()).thenReturn(List.of(requests));
        when(requestRepository.findAll(any())).thenCallRealMethod();
    }

    /**
     * A request sent to oneself is refused and nothing is saved.
     */
    @Test
    void sendRequestToSelfThrows() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ana));
        givenUsers(ana, bob);

        assertThrows(ValidationException.class, () -> requestService.sendRequest(1L, "ana1"));
        verify(requestRepository, never()).save(any());
    }

    /**
     * A second request while a PENDING one exists between the same two users is refused.
     */
    @Test
    void sendDuplicatePendingRequestThrows() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ana));
        givenUsers(ana, bob);
        givenRequests(new FriendRequest(10L, ana, bob, FriendRequestStatus.PENDING, LocalDateTime.now()));

        assertThrows(ValidationException.class, () -> requestService.sendRequest(1L, "bob2"));
        verify(requestRepository, never()).save(any());
    }

    /**
     * Approving a request makes it APPROVED and saves the friendship.
     */
    @Test
    void approveRequestSetsApprovedAndSavesFriendship() {
        FriendRequest request = new FriendRequest(10L, ana, bob, FriendRequestStatus.PENDING, LocalDateTime.now());
        when(requestRepository.findById(10L)).thenReturn(Optional.of(request));
        when(userRepository.findById(1L)).thenReturn(Optional.of(ana));
        when(userRepository.findById(2L)).thenReturn(Optional.of(bob));

        requestService.approve(10L, 2L);

        assertEquals(FriendRequestStatus.APPROVED, request.getStatus());
        verify(friendshipRepository).save(argThat(friendship -> friendship.getId().equals(new Pair<>(1L, 2L))));
        verify(requestRepository).update(request);
    }

    /**
     * Rejecting a request makes it REJECTED and no friendship is saved.
     */
    @Test
    void rejectRequestSetsRejectedAndDoesNotSaveFriendship() {
        FriendRequest request = new FriendRequest(10L, ana, bob, FriendRequestStatus.PENDING, LocalDateTime.now());
        when(requestRepository.findById(10L)).thenReturn(Optional.of(request));

        requestService.reject(10L, 2L);

        assertEquals(FriendRequestStatus.REJECTED, request.getStatus());
        verify(friendshipRepository, never()).save(any());
        verify(requestRepository).update(request);
    }
}