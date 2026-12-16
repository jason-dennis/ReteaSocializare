package ui;

import domain.User;
import exceptions.AppException;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Alert;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.Stage;
import service.ReportService;
import service.report.ActivityEntry;
import service.report.FriendSuggestion;
import service.report.UserStat;
import service.report.UserStatistics;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Controller of the Reports window. Shows the reports of the current user, one tab per report.
 * Every report is computed when its Show button is pressed.
 * An invalid period or an empty report is shown as a message, never as an exception.
 */
public class ReportsController {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    private Label currentUserLabel;

    @FXML
    private DatePicker fromDatePicker;
    @FXML
    private DatePicker toDatePicker;
    @FXML
    private TableView<ActivityEntry> historyTable;
    @FXML
    private TableColumn<ActivityEntry, String> historyDateColumn;
    @FXML
    private TableColumn<ActivityEntry, String> historyTypeColumn;
    @FXML
    private TableColumn<ActivityEntry, String> historyUserColumn;
    @FXML
    private TableColumn<ActivityEntry, String> historyStatusColumn;

    @FXML
    private Spinner<Integer> topNSpinner;
    @FXML
    private TableView<UserStat> topUsersTable;
    @FXML
    private TableColumn<UserStat, String> topUsernameColumn;
    @FXML
    private TableColumn<UserStat, String> topNameColumn;
    @FXML
    private TableColumn<UserStat, Long> topFriendsColumn;

    @FXML
    private TableView<FriendSuggestion> suggestionsTable;
    @FXML
    private TableColumn<FriendSuggestion, String> suggestionUsernameColumn;
    @FXML
    private TableColumn<FriendSuggestion, String> suggestionNameColumn;
    @FXML
    private TableColumn<FriendSuggestion, Long> suggestionCommonColumn;

    @FXML
    private PieChart requestsPieChart;
    @FXML
    private BarChart<String, Number> friendshipsBarChart;

    private final ObservableList<ActivityEntry> history = FXCollections.observableArrayList();
    private final ObservableList<UserStat> topUsers = FXCollections.observableArrayList();
    private final ObservableList<FriendSuggestion> suggestions = FXCollections.observableArrayList();

    private ReportService reportService;
    private Stage stage;
    private User currentUser;

    /**
     * Connects the columns to the data and prepares the inputs. Called by JavaFX after the FXML file is loaded.
     */
    @FXML
    public void initialize() {
        historyDateColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().date().format(DATE_FORMAT)));
        historyTypeColumn.setCellValueFactory(cell -> new SimpleStringProperty(describe(cell.getValue())));
        historyUserColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().otherUser().getUsername()));
        historyStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(
                cell.getValue().status() == null ? "-" : cell.getValue().status().name()));

        topUsernameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().user().getUsername()));
        topNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(fullName(cell.getValue().user())));
        topFriendsColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().friendCount()));

        suggestionUsernameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().user().getUsername()));
        suggestionNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(fullName(cell.getValue().user())));
        suggestionCommonColumn.setCellValueFactory(cell -> new SimpleObjectProperty<>(cell.getValue().commonFriends()));

        historyTable.setItems(history);
        topUsersTable.setItems(topUsers);
        suggestionsTable.setItems(suggestions);

        topNSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 5));
        toDatePicker.setValue(LocalDate.now());
        fromDatePicker.setValue(LocalDate.now().minusMonths(1));
    }

    /**
     * Gives the controller the service, its window and the user whose reports are shown.
     *
     * @param reportService the report service
     * @param stage         the window of this controller
     * @param currentUser   the current user
     */
    public void setService(ReportService reportService, Stage stage, User currentUser) {
        this.reportService = reportService;
        this.stage = stage;
        this.currentUser = currentUser;
        currentUserLabel.setText("Reports for " + currentUser.getUsername());
    }

    /** R1. Shows the activity of the current user in the chosen period. */
    @FXML
    private void handleShowHistory() {
        runSafely(() -> {
            history.clear();
            List<ActivityEntry> entries = reportService.activityInPeriod(
                    currentUser.getId(), fromDatePicker.getValue(), toDatePicker.getValue());
            if (entries.isEmpty()) {
                showEmptyReport("There is no activity in the chosen period.");
                return;
            }
            history.setAll(entries);
        });
    }

    /** R2. Shows the N users with the most friends. */
    @FXML
    private void handleShowTopUsers() {
        runSafely(() -> {
            topUsers.clear();
            List<UserStat> stats = reportService.topUsersByFriends(topNSpinner.getValue());
            if (stats.isEmpty()) {
                showEmptyReport("There are no users.");
                return;
            }
            topUsers.setAll(stats);
        });
    }

    /** R3. Shows the friend suggestions for the current user. */
    @FXML
    private void handleShowSuggestions() {
        runSafely(() -> {
            suggestions.clear();
            List<FriendSuggestion> found = reportService.friendSuggestions(currentUser.getId());
            if (found.isEmpty()) {
                showEmptyReport("There are no friend suggestions for " + currentUser.getUsername() + ".");
                return;
            }
            suggestions.setAll(found);
        });
    }

    /** R4. Shows the requests by status and the new friendships by month for the current user. */
    @FXML
    private void handleShowStatistics() {
        runSafely(() -> {
            requestsPieChart.getData().clear();
            friendshipsBarChart.getData().clear();
            UserStatistics statistics = reportService.statistics(currentUser.getId());
            if (statistics.isEmpty()) {
                showEmptyReport(currentUser.getUsername() + " has no requests and no friendships.");
                return;
            }
            requestsPieChart.getData().setAll(statistics.requestsByStatus().stream()
                    .filter(statusCount -> statusCount.count() > 0)
                    .map(statusCount -> new PieChart.Data(
                            statusCount.status().name() + " (" + statusCount.count() + ")", statusCount.count()))
                    .collect(Collectors.toList()));

            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.getData().setAll(statistics.friendshipsByMonth().stream()
                    .map(monthlyCount -> new XYChart.Data<String, Number>(
                            monthlyCount.month().toString(), monthlyCount.count()))
                    .collect(Collectors.toList()));
            friendshipsBarChart.getData().add(series);
        });
    }

    /**
     * Returns the text shown for the kind of an activity entry.
     *
     * @param entry the activity entry
     * @return the description of the activity
     */
    private static String describe(ActivityEntry entry) {
        return switch (entry.type()) {
            case FRIENDSHIP_CREATED -> "Became friends";
            case REQUEST_SENT -> "Request sent";
            case REQUEST_RECEIVED -> "Request received";
        };
    }

    /**
     * Returns the full name of a user.
     *
     * @param user the user
     * @return the first name followed by the last name
     */
    private static String fullName(User user) {
        return user.getFirstName() + " " + user.getLastName();
    }

    /**
     * Tells the user that a report has no data.
     *
     * @param text the message
     */
    private void showEmptyReport(String text) {
        MessageAlert.showMessage(stage, Alert.AlertType.INFORMATION, "Empty report", text);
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
            MessageAlert.showErrorMessage(stage, "Invalid data: " + e.getMessage());
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(stage, e.getMessage());
        } catch (IllegalArgumentException e) {
            MessageAlert.showErrorMessage(stage, "Invalid argument: " + e.getMessage());
        } catch (AppException e) {
            MessageAlert.showErrorMessage(stage, e.getMessage());
        }
    }
}