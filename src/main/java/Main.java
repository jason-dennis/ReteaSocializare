import config.AppConfig;
import domain.Friendship;
import domain.Pair;
import domain.User;
import exceptions.AppException;
import exceptions.ValidationException;
import repository.Repository;
import repository.RepositoryFactory;
import service.FriendshipService;
import service.NetworkService;
import service.UserService;
import service.observer.GraphEventPublisher;
import service.strategy.StrategyFactory.StrategyType;
import ui.ConsoleUI;
import validation.FriendshipValidator;
import validation.UserValidator;
import validation.Validator;

/**
 * Entry point of the application. Creates all objects and connects them.
 */
public class Main {

    /**
     * Starts the application.
     *
     * @param args command line arguments, not used
     */
    public static void main(String[] args) {

        try {
            AppConfig config = AppConfig.load("config.properties");
            RepositoryFactory repositoryFactory = new RepositoryFactory(config);

            Validator<User> atLeastOneDigitUsername = user ->{
                if (user.getUsername() == null || user.getUsername().chars().noneMatch(Character::isDigit)) {
                    throw new ValidationException("Username must contain at least one digit");
                }
            };

            Validator<User> userValidator = new UserValidator().andThen(atLeastOneDigitUsername);
            FriendshipValidator friendshipValidator = new FriendshipValidator();

            Repository<Long, User> userRepository = repositoryFactory.createUserRepository(userValidator);
            Repository<Pair<Long, Long>, Friendship> friendshipRepository = repositoryFactory.createFriendshipRepository(friendshipValidator);

            GraphEventPublisher publisher = new GraphEventPublisher();

            UserService userService = new UserService(userRepository, friendshipRepository, new UserValidator(), publisher);
            FriendshipService friendshipService = new FriendshipService(friendshipRepository, userRepository, new FriendshipValidator(), publisher);

            NetworkService networkService = new NetworkService(userRepository, friendshipRepository, StrategyType.BFS);
            publisher.subscribe(networkService);

            int pageSize = Integer.parseInt(config.getRequired("page.size"));
            ConsoleUI ui = new ConsoleUI(userService, friendshipService, networkService,pageSize);
            ui.run();
        } catch (AppException | UnsupportedOperationException e) {
            System.out.println("The application could not start: " + e.getMessage());
        }
    }
}