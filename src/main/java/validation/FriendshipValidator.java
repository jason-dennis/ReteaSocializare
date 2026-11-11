package validation;

import domain.Friendship;
import exceptions.ValidationException;

/**
 * Validates friendships: a user cannot be friends with themselves.
 * Checking that both users exist is done in the service layer,
 * because it requires access to the repository.
 */
public class FriendshipValidator implements Validator<Friendship> {

    /**
     * Checks whether the given friendship is valid.
     *
     * @param friendship the friendship to validate
     * @throws ValidationException if the friendship is invalid
     */
    @Override
    public void validate(Friendship friendship) {
        if (friendship == null) {
            throw new ValidationException("Friendship must not be null.");
        }
        if (friendship.getUser1Id().equals(friendship.getUser2Id())) {
            throw new ValidationException("A user cannot be friends with themselves.");
        }
    }
}