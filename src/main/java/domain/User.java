package domain;

/**
 * A user of the social network.
 * The username is unique across the network; uniqueness is enforced by the service layer.
 */
public class User extends Entity<Long> {
    private String username;
    private String firstName;
    private String lastName;

    /**
     * Creates a new user.
     *
     * @param id        the unique identifier of the user
     * @param username  the unique username
     * @param firstName the first name
     * @param lastName  the last name
     */
    public User(Long id, String username, String firstName, String lastName) {
        setId(id);
        this.username = username;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    /**
     * Returns the username.
     *
     * @return the username
     */
    public String getUsername() {
        return username;
    }

    /**
     * Sets the username.
     *
     * @param username the new username
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * Returns the first name.
     *
     * @return the first name
     */
    public String getFirstName() {
        return firstName;
    }

    /**
     * Sets the first name.
     *
     * @param firstName the new first name
     */
    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    /**
     * Returns the last name.
     *
     * @return the last name
     */
    public String getLastName() {
        return lastName;
    }

    /**
     * Sets the last name.
     *
     * @param lastName the new last name
     */
    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    /**
     * Returns a readable representation of the user.
     *
     * @return the user as text
     */
    @Override
    public String toString() {
        return "User{id=" + getId() + ", username=" + username + ", " + firstName + " " + lastName + "}";
    }
}