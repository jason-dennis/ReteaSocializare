package ui;

import domain.FriendRequest;
import domain.User;
import exceptions.AppException;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import service.FriendRequestService;
import service.FriendshipService;
import service.ReportService;
import service.UserService;
import util.paging.Page;
import util.paging.Pageable;
import util.observer.EntityChangeEvent;
import util.observer.Observer;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Controller of the main window.
 * Shows the users page by page; the selected user is the current user,
 * for whom the friends (page by page) and the received friend requests are shown.
 * Observes the services and reloads the data after every change.
 */
public class MainController implements Observer<EntityChangeEvent> {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    private TableView<User> usersTable;
    @FXML
    private TableColumn<User, Long> userIdColumn;
    @FXML
    private TableColumn<User, String> usernameColumn;
    @FXML
    private TableColumn<User, String> firstNameColumn;
    @FXML
    private TableColumn<User, String> lastNameColumn;
    @FXML
    private Label usersPageLabel;

    @FXML
    private Label currentUserLabel;
    @FXML
    private TableView<User> friendsTable;
    @FXML
    private TableColumn<User, String> friendUsernameColumn;
    @FXML
    private TableColumn<User, String> friendFirstNameColumn;
    @FXML
    private TableColumn<User, String> friendLastNameColumn;
    @FXML
    private Label friendsPageLabel;

    @FXML
    private TableView<FriendRequest> requestsTable;
    @FXML
    private TableColumn<FriendRequest, String> requestFromColumn;
    @FXML
    private TableColumn<FriendRequest, String> requestDateColumn;
    @FXML
    private TableColumn<FriendRequest, String> requestStatusColumn;
    @FXML
    private TextField receiverUsernameField;

    private final ObservableList<User> users = FXCollections.observableArrayList();
    private final ObservableList<User> friends = FXCollections.observableArrayList();
    private final ObservableList<FriendRequest> requests = FXCollections.observableArrayList();

    private UserService userService;
    private FriendshipService friendshipService;
    private FriendRequestService requestService;
    private ReportService reportService;
    private int pageSize;

    private int usersPageNumber = 0;
    private int usersTotalPages = 1;
    private int friendsPageNumber = 0;
    private int friendsTotalPages = 1;
    private User currentUser;

    /**
     * Connects the columns to the data. Called by JavaFX after the FXML file is loaded.
     */
    @FXML
    public void initialize() {
        userIdColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().getId()));
        usernameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getUsername()));
        firstNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFirstName()));
        lastNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getLastName()));

        friendUsernameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getUsername()));
        friendFirstNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFirstName()));
        friendLastNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getLastName()));

        requestFromColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getFrom().getUsername()));
        requestDateColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDate().format(DATE_FORMAT)));
        requestStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getStatus().name()));

        usersTable.setItems(users);
        friendsTable.setItems(friends);
        requestsTable.setItems(requests);

        usersTable.getSelectionModel().selectedItemProperty()
                .addListener((observable, oldUser, newUser) -> onUserSelected(newUser));
    }

    /**
     * Gives the controller the services, registers it as observer and shows the first page of users.
     *
     * @param userService       the user service
     * @param friendshipService the friendship service
     * @param requestService    the friend request service
     * @param reportService     the report service
     * @param pageSize          the number of rows on a page
     */
    public void setServices(UserService userService, FriendshipService friendshipService,
                            FriendRequestService requestService, ReportService reportService, int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.requestService = requestService;
        this.reportService = reportService;
        this.pageSize = pageSize;
        userService.addObserver(this);
        friendshipService.addObserver(this);
        requestService.addObserver(this);
        runSafely(this::loadUsers);
    }

    /**
     * Reloads the data after a service changed it.
     *
     * @param event the change
     */
    @Override
    public void update(EntityChangeEvent event) {
        runSafely(this::loadUsers);
    }

    /** Shows the previous page of users. */
    @FXML
    private void handleUsersPrevious() {
        if (usersPageNumber > 0) {
            usersPageNumber--;
            runSafely(this::loadUsers);
        }
    }

    /** Shows the next page of users. */
    @FXML
    private void handleUsersNext() {
        if (usersPageNumber + 1 < usersTotalPages) {
            usersPageNumber++;
            runSafely(this::loadUsers);
        }
    }

    /** Shows the previous page of friends of the current user. */
    @FXML
    private void handleFriendsPrevious() {
        if (currentUser != null && friendsPageNumber > 0) {
            friendsPageNumber--;
            runSafely(this::loadCurrentUserData);
        }
    }

    /** Shows the next page of friends of the current user. */
    @FXML
    private void handleFriendsNext() {
        if (currentUser != null && friendsPageNumber + 1 < friendsTotalPages) {
            friendsPageNumber++;
            runSafely(this::loadCurrentUserData);
        }
    }

    /** Opens the edit window with no user, to add a new one. */
    @FXML
    private void handleAddUser() {
        showEditWindow(null);
    }

    /** Opens the edit window with the selected user. */
    @FXML
    private void handleEditUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(stage(), "Select a user first.");
            return;
        }
        showEditWindow(selected);
    }

    /** Deletes the selected user after the user confirms. */
    @FXML
    private void handleDeleteUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(stage(), "Select a user first.");
            return;
        }
        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.initOwner(stage());
        confirmation.setHeaderText("Delete user");
        confirmation.setContentText("Delete " + selected.getUsername() + "? Their friendships and requests are deleted too.");
        Optional<ButtonType> answer = confirmation.showAndWait();
        if (answer.isPresent() && answer.get() == ButtonType.OK) {
            runSafely(() -> userService.removeUser(selected.getId()));
        }
    }

    /** Sends a friend request from the current user to the username written in the text field. */
    @FXML
    private void handleSendRequest() {
        if (currentUser == null) {
            MessageAlert.showErrorMessage(stage(), "Select the user who sends the request.");
            return;
        }
        runSafely(() -> {
            requestService.sendRequest(currentUser.getId(), receiverUsernameField.getText());
            receiverUsernameField.clear();
            MessageAlert.showMessage(stage(), Alert.AlertType.INFORMATION, "Request sent",
                    "The friend request was sent.");
        });
    }

    /** Approves the selected request in the name of the current user. */
    @FXML
    private void handleApprove() {
        FriendRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(stage(), "Select a request first.");
            return;
        }
        runSafely(() -> requestService.approve(selected.getId(), currentUser.getId()));
    }

    /** Rejects the selected request in the name of the current user. */
    @FXML
    private void handleReject() {
        FriendRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.showErrorMessage(stage(), "Select a request first.");
            return;
        }
        runSafely(() -> requestService.reject(selected.getId(), currentUser.getId()));
    }

    /** Opens the Reports window for the current user. */
    @FXML
    private void handleOpenReports() {
        if (currentUser == null) {
            MessageAlert.showErrorMessage(stage(), "Select a user first.");
            return;
        }
        showReportsWindow(currentUser);
    }

    /**
     * Loads the current page of users. If the page became empty after a delete, moves one page back.
     * Selects again the current user if they are still on the page.
     */
    private void loadUsers() {
        Long selectedId = currentUser == null ? null : currentUser.getId();
        Page<User> page = userService.findAllOnPage(new Pageable(usersPageNumber, pageSize));
        if (page.elementsOnPage().isEmpty() && usersPageNumber > 0) {
            usersPageNumber--;
            loadUsers();
            return;
        }
        usersTotalPages = totalPages(page.totalNumberOfElements());
        users.setAll(page.elementsOnPage());
        usersPageLabel.setText("Page " + (usersPageNumber + 1) + " of " + usersTotalPages);

        users.stream()
                .filter(user -> user.getId().equals(selectedId))
                .findFirst()
                .ifPresentOrElse(user -> usersTable.getSelectionModel().select(user), this::clearCurrentUser);
    }

    /**
     * Makes the selected user the current user and shows their data.
     * A null selection is ignored, because the table clears its selection while it is reloaded.
     *
     * @param user the selected user, or null
     */
    private void onUserSelected(User user) {
        if (user == null) {
            return;
        }
        if (currentUser == null || !currentUser.getId().equals(user.getId())) {
            friendsPageNumber = 0;
        }
        currentUser = user;
        runSafely(this::loadCurrentUserData);
    }

    /**
     * Loads the current page of friends and the received requests of the current user.
     */
    private void loadCurrentUserData() {
        currentUserLabel.setText("Current user: " + currentUser.getUsername());
        Page<User> page = friendshipService.findFriendsOnPage(currentUser.getId(), new Pageable(friendsPageNumber, pageSize));
        if (page.elementsOnPage().isEmpty() && friendsPageNumber > 0) {
            friendsPageNumber--;
            loadCurrentUserData();
            return;
        }
        friendsTotalPages = totalPages(page.totalNumberOfElements());
        friends.setAll(page.elementsOnPage());
        friendsPageLabel.setText("Page " + (friendsPageNumber + 1) + " of " + friendsTotalPages);
        requests.setAll(requestService.findReceivedRequests(currentUser.getId()));
    }

    /**
     * Clears the panel of the current user.
     */
    private void clearCurrentUser() {
        currentUser = null;
        friendsPageNumber = 0;
        friendsTotalPages = 1;
        friends.clear();
        requests.clear();
        currentUserLabel.setText("Select a user");
        friendsPageLabel.setText("Page 1 of 1");
    }

    /**
     * Opens the window that adds or edits a user and waits until it is closed.
     *
     * @param user the user to edit, or null to add a new user
     */
    private void showEditWindow(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("edit-user-view.fxml"));
            Stage dialogStage = new Stage();
            dialogStage.setTitle(user == null ? "Add user" : "Edit user");
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(stage());
            dialogStage.setScene(new Scene(loader.load()));
            EditUserController controller = loader.getController();
            controller.setService(userService, dialogStage, user);
            dialogStage.showAndWait();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(stage(), "The edit window could not be opened: " + e.getMessage());
        }
    }

    /**
     * Opens the Reports window for a user. The window does not block the main window.
     *
     * @param user the user whose reports are shown
     */
    private void showReportsWindow(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(StartApplication.class.getResource("reports-view.fxml"));
            Stage reportsStage = new Stage();
            reportsStage.setTitle("Reports - " + user.getUsername());
            reportsStage.initOwner(stage());
            reportsStage.setScene(new Scene(loader.load()));
            ReportsController controller = loader.getController();
            controller.setService(reportService, reportsStage, user);
            reportsStage.show();
        } catch (IOException e) {
            MessageAlert.showErrorMessage(stage(), "The reports window could not be opened: " + e.getMessage());
        }
    }

    /**
     * Runs an action and shows a specific message if it fails.
     *
     * @param action the action to run
     */
    private void runSafely(Runnable action) {
        try {
            action.run();
        } catch (ValidationException e) {
            MessageAlert.showErrorMessage(stage(), "Invalid data: " + e.getMessage());
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(stage(), e.getMessage());
        } catch (IllegalArgumentException e) {
            MessageAlert.showErrorMessage(stage(), "Invalid argument: " + e.getMessage());
        } catch (AppException e) {
            MessageAlert.showErrorMessage(stage(), e.getMessage());
        }
    }

    /**
     * Computes the number of pages; an empty list still has one page.
     *
     * @param totalElements the number of elements over all pages
     * @return the number of pages
     */
    private int totalPages(int totalElements) {
        return Math.max(1, (totalElements + pageSize - 1) / pageSize);
    }

    /**
     * Returns the window of this controller.
     *
     * @return the main window
     */
    private Stage stage() {
        return (Stage) usersTable.getScene().getWindow();
    }
}