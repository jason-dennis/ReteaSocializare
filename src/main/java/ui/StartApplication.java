package ui;

import config.AppConfig;
import domain.FriendRequest;
import domain.Friendship;
import domain.Pair;
import domain.User;
import exceptions.AppException;
import exceptions.ValidationException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import repository.Repository;
import repository.RepositoryFactory;
import service.FriendRequestService;
import service.FriendshipService;
import service.NetworkService;
import service.ReportService;
import service.UserService;
import service.observer.GraphEventPublisher;
import service.strategy.StrategyFactory.StrategyType;
import validation.FriendshipValidator;
import validation.UserValidator;
import validation.Validator;

import java.io.IOException;

/**
 * Entry point of the graphical application. Replaces the console Main.
 * Builds the repositories (through the factory) and the services,
 * loads the main window and gives the services to its controller.
 */
public class StartApplication extends Application {

    /**
     * Builds the application and shows the main window.
     * If the application cannot start, shows the reason and closes.
     *
     * @param stage the main window, given by JavaFX
     * @throws IOException if the FXML file cannot be loaded
     */
    @Override
    public void start(Stage stage) throws IOException {
        UserService userService;
        FriendshipService friendshipService;
        FriendRequestService requestService;
        ReportService reportService;
        int pageSize;
        try {
            AppConfig config = AppConfig.load("config.properties");
            RepositoryFactory repositoryFactory = new RepositoryFactory(config);

            Validator<User> atLeastOneDigitUsername = user -> {
                if (user.getUsername() == null || user.getUsername().chars().noneMatch(Character::isDigit)) {
                    throw new ValidationException("Username must contain at least one digit");
                }
            };

            Validator<User> userValidator = new UserValidator().andThen(atLeastOneDigitUsername);
            FriendshipValidator friendshipValidator = new FriendshipValidator();

            Repository<Long, User> userRepository = repositoryFactory.createUserRepository(userValidator);
            Repository<Pair<Long, Long>, Friendship> friendshipRepository =
                    repositoryFactory.createFriendshipRepository(friendshipValidator);
            Repository<Long, FriendRequest> requestRepository = repositoryFactory.createFriendRequestRepository();

            GraphEventPublisher publisher = new GraphEventPublisher();

            userService = new UserService(userRepository, friendshipRepository, new UserValidator(), publisher);
            friendshipService = new FriendshipService(friendshipRepository, userRepository,
                    new FriendshipValidator(), publisher);
            requestService = new FriendRequestService(requestRepository, userRepository, friendshipService);
            reportService = new ReportService(userRepository, friendshipRepository, requestRepository);

            NetworkService networkService = new NetworkService(userRepository, friendshipRepository, StrategyType.BFS);
            publisher.subscribe(networkService);

            pageSize = Integer.parseInt(config.getRequired("page.size"));
        } catch (AppException | IllegalArgumentException e) {
            MessageAlert.showErrorMessage(null, "The application could not start: " + e.getMessage());
            Platform.exit();
            return;
        }

        FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("main-view.fxml"));
        Scene scene = new Scene(loader.load());
        stage.setTitle("Social network");
        stage.setScene(scene);

        MainController controller = loader.getController();
        controller.setServices(userService, friendshipService, requestService, reportService, pageSize);

        stage.show();
    }

    /**
     * Starts JavaFX.
     *
     * @param args command line arguments, not used
     */
    public static void main(String[] args) {
        launch(args);
    }
}