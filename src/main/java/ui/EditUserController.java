package ui;

import domain.User;
import exceptions.AppException;
import exceptions.RepositoryException;
import exceptions.ValidationException;
import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import service.UserService;

/**
 * Controller of the window that adds a new user or edits an existing one.
 * It receives null when a user is added and the selected user when a user is edited.
 */
public class EditUserController {
    @FXML
    private TextField usernameField;
    @FXML
    private TextField firstNameField;
    @FXML
    private TextField lastNameField;

    private UserService userService;
    private Stage dialogStage;
    private User user;

    /**
     * Gives the controller what it needs and fills the fields when a user is edited.
     *
     * @param userService the user service
     * @param dialogStage the window of this controller
     * @param user        the user to edit, or null to add a new user
     */
    public void setService(UserService userService, Stage dialogStage, User user) {
        this.userService = userService;
        this.dialogStage = dialogStage;
        this.user = user;
        if (user != null) {
            usernameField.setText(user.getUsername());
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
        }
    }

    /**
     * Adds or updates the user and closes the window. On error, shows the message and keeps the window open.
     */
    @FXML
    private void handleSave() {
        String username = usernameField.getText();
        String firstName = firstNameField.getText();
        String lastName = lastNameField.getText();
        try {
            if (user == null) {
                userService.addUser(username, firstName, lastName);
            } else {
                userService.updateUser(user.getId(), username, firstName, lastName);
            }
            dialogStage.close();
        } catch (ValidationException e) {
            MessageAlert.showErrorMessage(dialogStage, "Invalid data: " + e.getMessage());
        } catch (RepositoryException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        } catch (IllegalArgumentException e) {
            MessageAlert.showErrorMessage(dialogStage, "Invalid argument: " + e.getMessage());
        } catch (AppException e) {
            MessageAlert.showErrorMessage(dialogStage, e.getMessage());
        }
    }

    /**
     * Closes the window without saving.
     */
    @FXML
    private void handleCancel() {
        dialogStage.close();
    }
}