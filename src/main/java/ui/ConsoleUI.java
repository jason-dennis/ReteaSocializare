package ui;

import domain.Friendship;
import domain.User;
import domain.criteria.UserCriteria;
import exceptions.AppException;
import service.FriendshipService;
import service.NetworkService;
import service.UserService;
import service.strategy.StrategyFactory.StrategyType;
import java.util.List;
import java.util.Scanner;
import java.util.function.Predicate;
import util.paging.Page;
import util.paging.Pageable;
import java.util.function.Function;


/**
 * Console user interface. Reads commands from the user,
 * calls the services and displays the results or errors.
 */
public class ConsoleUI {
    private final UserService userService;
    private final FriendshipService friendshipService;
    private final NetworkService networkService;
    private final Scanner scanner = new Scanner(System.in);

    private final int pageSize;
    /**
     * Creates the console interface.
     *
     * @param userService       the service for users
     * @param friendshipService the service for friendships
     * @param networkService    the service for network-wide questions
     */
    public ConsoleUI(UserService userService, FriendshipService friendshipService, NetworkService networkService, int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.networkService = networkService;
        this.pageSize = pageSize;
    }

    /**
     * Starts the menu loop. Runs until the user chooses to exit.
     */
    public void run() {
        boolean running = true;
        while (running) {
            printMenu();
            String option = readString("Option: ");
            try {
                switch (option) {
                    case "1" -> addUser();
                    case "2" -> removeUser();
                    case "3" -> listUsers();
                    case "4" -> addFriendship();
                    case "5" -> removeFriendship();
                    case "6" -> listFriendships();
                    case "7" -> showCommunityCount();
                    case "8" -> showMostSociableCommunity();
                    case "9" -> changeStrategy();
                    case "10" -> showCommunities();
                    case "11" -> searchUsers();
                    case "12" -> updateUser();
                    case "13" -> showUsersPaged();
                    case "14" -> showFriendsPaged();
                    case "0" -> running = false;
                    default -> System.out.println("Invalid option.");
                }
            } catch (AppException | UnsupportedOperationException e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }

    /**
     * Displays the available options.
     */
    private void printMenu() {
        System.out.println();
        System.out.println("1. Add user");
        System.out.println("2. Remove user");
        System.out.println("3. List users");
        System.out.println("4. Add friendship");
        System.out.println("5. Remove friendship");
        System.out.println("6. List friendships");
        System.out.println("7. Number of communities");
        System.out.println("8. Most sociable community");
        System.out.println("9. Change community strategy");
        System.out.println("10. Show all communities");
        System.out.println("11. Search users");
        System.out.println("12. Update user");
        System.out.println("13. Show Users Paged");
        System.out.println("14. Show Friends Paged");
        System.out.println("0. Exit");
    }

    /**
     * Shows the users page by page.
     */
    private void showUsersPaged() {
        browse(userService::findAllOnPage);
    }

    /**
     * Reads a user id and shows the friends of that user page by page.
     */
    private void showFriendsPaged() {
        System.out.print("User Id: ");
        Long userId = Long.parseLong(scanner.nextLine().trim());
        browse(pageable -> friendshipService.findFriendsOnPage(userId, pageable));
    }

    /**
     * Shows the pages returned by a loader and lets the user move forward and backward.
     *
     * @param loader returns the page for a given page request
     * @param <E>    the type of the elements on a page
     */
    private <E> void browse(Function<Pageable, Page<E>> loader) {
        int pageNumber = 0;
        while (true) {
            Page<E> page = loader.apply(new Pageable(pageNumber, pageSize));
            if (page.elementsOnPage().isEmpty() && pageNumber > 0) {
                pageNumber--;
                continue;
            }

            int totalPages = Math.max(1, (page.totalNumberOfElements() + pageSize - 1) / pageSize);

            if (page.elementsOnPage().isEmpty()) {
                System.out.println("No Entry");
            } else {
                page.elementsOnPage().forEach(System.out::println);
            }
            System.out.println("Page " + (pageNumber + 1) + " din " + totalPages);
            System.out.print("[n] Next  [p] Previous  [q] Quit: ");

            String command = scanner.nextLine().trim();
            if (command.equals("n") && pageNumber + 1 < totalPages) {
                pageNumber++;
            } else if (command.equals("p") && pageNumber > 0) {
                pageNumber--;
            } else if (command.equals("q")) {
                return;
            }
        }
    }

    /**
     * Displays the search menu, reads the chosen option and its parameters
     * from the console, builds the corresponding search criteria and prints
     * the matching users.
     * <p>
     * Each option demonstrates a different way of combining criteria from
     * {@link UserCriteria}:
     * <ul>
     *     <li>{@link Predicate#and(Predicate)} - exact last name and username prefix</li>
     *     <li>{@link Predicate#or(Predicate)} - username prefix or exact last name</li>
     *     <li>{@link Predicate#negate()} - users with a different last name</li>
     *     <li>{@link Predicate#not(Predicate)} - users whose username does not start with a prefix</li>
     * </ul>
     */
    private void searchUsers() {
        System.out.println("1. Last name is X AND username starts with Y");
        System.out.println("2. Username starts with X OR last name is Y");
        System.out.println("3. Last name is NOT X");
        System.out.println("4. Username does NOT start with X");
        System.out.print("Option: ");
        String option = scanner.nextLine();

        Predicate<User> filter;
        switch (option) {
            case "1" -> {
                System.out.print("Last name: ");
                String lastName = scanner.nextLine();
                System.out.print("Username prefix: ");
                String usernamePrefix = scanner.nextLine();
                filter = UserCriteria.hasLastName(lastName)
                        .and(UserCriteria.usernameStartsWith(usernamePrefix));
            }
            case "2" -> {
                System.out.print("Username prefix: ");
                String usernamePrefix = scanner.nextLine();
                System.out.print("Last name: ");
                String lastName = scanner.nextLine();
                filter = UserCriteria.usernameStartsWith(usernamePrefix)
                        .or(UserCriteria.hasLastName(lastName));
            }
            case "3" -> {
                System.out.print("Last name: ");
                String lastName = scanner.nextLine();
                filter = UserCriteria.hasLastName(lastName).negate();
            }
            case "4" -> {
                System.out.print("Username prefix: ");
                String usernamePrefix = scanner.nextLine();
                filter = Predicate.not(UserCriteria.usernameStartsWith(usernamePrefix));
            }
            default -> {
                System.out.println("Invalid option");
                return;
            }
        }

        List<User> result = userService.findUsers(filter);
        if (result.isEmpty()) {
            System.out.println("No users found");
        } else {
            result.forEach(this::printUser);
        }
    }

    /**
     * Displays every community and its users.
     */
    private void showCommunities() {
        List<List<User>> communities = networkService.getCommunities();
        if (communities.isEmpty()) {
            System.out.println("No users.");
            return;
        }
        int index = 1;
        for (List<User> community : communities) {
            System.out.println("Community " + index + ":");
            community.forEach(user -> System.out.println("  " + user));
            index++;
        }
    }

    /**
     * Reads the data of a new user and adds it. The id is generated automatically.
     */
    private void addUser() {
        String username = readString("Username: ");
        String firstName = readString("First name: ");
        String lastName = readString("Last name: ");
        Long id = userService.addUser(username, firstName, lastName);
        System.out.println("User added with id " + id + ".");
    }

    /**
     * Reads the username of an existing user and its new data, and updates the user.
     */
    private void updateUser() {
        String username = readString("Current username: ");
        Long id = userService.findByUsername(username).getId();
        String newUsername = readString("New username: ");
        String firstName = readString("New first name: ");
        String lastName = readString("New last name: ");
        User updated = userService.updateUser(id, newUsername, firstName, lastName);
        System.out.println("Updated: " + updated);
    }

    /**
     * Reads a user id and removes the user together with their friendships.
     */
    private void removeUser() {
        String username = readString("Username: ");
        Long id = userService.findByUsername(username).getId();
        User removed = userService.removeUser(id);
        System.out.println("Removed: " + removed);
    }

    /**
     * Displays all users.
     */
    private void listUsers() {
        List<User> users = userService.getAllUsers();
        if (users.isEmpty()) {
            System.out.println("No users.");
            return;
        }
        users.forEach(this::printUser);
    }

    /**
     * Reads two usernames and adds a friendship between the two users.
     */
    private void addFriendship() {
        String username1 = readString("First username: ");
        String username2 = readString("Second username: ");
        Long userId1 = userService.findByUsername(username1).getId();
        Long userId2 = userService.findByUsername(username2).getId();
        friendshipService.addFriendship(userId1, userId2);
        System.out.println("Friendship added.");
    }

    /**
     * Reads two user ids and removes the friendship between them.
     */
    private void removeFriendship() {
        String username1 = readString("First username: ");
        String username2 = readString("Second username: ");
        Long userId1 = userService.findByUsername(username1).getId();
        Long userId2 = userService.findByUsername(username2).getId();
        Friendship removed = friendshipService.removeFriendship(userId1, userId2);
        System.out.println("Removed: " + removed);
    }

    /**
     * Displays all friendships.
     */
    private void listFriendships() {
        List<Friendship> friendships = friendshipService.getAllFriendships();
        if (friendships.isEmpty()) {
            System.out.println("No friendships.");
            return;
        }
        friendships.forEach(System.out::println);
    }

    /**
     * Displays the number of communities.
     */
    private void showCommunityCount() {
        System.out.println("Number of communities: " + networkService.countCommunities());
    }

    /**
     * Displays the users of the most sociable community.
     */
    private void showMostSociableCommunity() {
        List<User> community = networkService.mostSociableCommunity();
        if (community.isEmpty()) {
            System.out.println("No users.");
            return;
        }
        System.out.println("Most sociable community:");
        community.forEach(System.out::println);
    }

    /**
     * Lets the user choose the strategy used to find communities.
     */
    private void changeStrategy() {
        System.out.println("1. BFS");
        System.out.println("2. Union-Find");
        String choice = readString("Strategy: ");
        switch (choice) {
            case "1" -> networkService.changeStrategy(StrategyType.BFS);
            case "2" -> networkService.changeStrategy(StrategyType.UNION_FIND);
            default -> {
                System.out.println("Invalid strategy.");
                return;
            }
        }
        System.out.println("Strategy changed.");
    }

    /**
     * Reads a line of text, without leading and trailing spaces.
     *
     * @param prompt the text displayed before reading
     * @return the text entered by the user
     */
    private String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    /**
     * Prints the details of a user on a single line.
     *
     * @param user the user to print
     */
    private void printUser(User user) {
        System.out.println(user.getId() + " | " + user.getUsername() + " | "
                + user.getFirstName() + " " + user.getLastName());
    }

}