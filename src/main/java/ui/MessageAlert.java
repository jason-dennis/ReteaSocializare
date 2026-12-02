package ui;

import javafx.scene.control.Alert;
import javafx.stage.Stage;

/**
 * Shows messages to the user in dialog windows.
 */
public final class MessageAlert {

    private MessageAlert() {
    }

    /**
     * Shows a message and waits until the user closes it.
     *
     * @param owner  the window that owns the dialog
     * @param type   the type of the dialog
     * @param header the title of the message
     * @param text   the message
     */
    public static void showMessage(Stage owner, Alert.AlertType type, String header, String text) {
        Alert alert = new Alert(type);
        alert.initOwner(owner);
        alert.setHeaderText(header);
        alert.setContentText(text);
        alert.showAndWait();
    }

    /**
     * Shows an error message and waits until the user closes it.
     *
     * @param owner the window that owns the dialog
     * @param text  the error message
     */
    public static void showErrorMessage(Stage owner, String text) {
        showMessage(owner, Alert.AlertType.ERROR, "Error", text);
    }
}