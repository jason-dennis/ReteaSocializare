package domain.criteria;

import domain.User;

import java.util.function.Predicate;

public final class UserCriteria {

    private UserCriteria(){}

    /**
     * Creates a criterion that matches users with the given last name.
     *
     * @param lastName the last name to match exactly
     * @return a predicate that is true for users whose last name equals {@code lastName}
     */
    public static Predicate<User> hasLastName(String lastName){
        return new Predicate<User>() {
            @Override
            public boolean test(User user) {
                return user.getLastName().equals(lastName);
            }
        };
    }
    /**
     * Creates a criterion that matches users with the given first name.
     *
     * @param firstName the first name to match exactly
     * @return a predicate that is true for users whose first name equals {@code firstName}
     */
    public static Predicate<User> hasFirstName(String firstName){
        return new Predicate<User>() {
            @Override
            public boolean test(User user) {
                return user.getFirstName().equals(firstName);
            }
        };
    }
    /**
     * Creates a criterion that matches users whose username starts with the given prefix.
     *
     * @param prefix the prefix the username must start with
     * @return a predicate that is true for users whose username starts with {@code prefix}
     */
    public static Predicate<User> usernameStartsWith(String prefix){
        return new Predicate<User>() {
            @Override
            public boolean test(User user) {
                return user.getUsername().startsWith(prefix);
            }
        };
    }

}
