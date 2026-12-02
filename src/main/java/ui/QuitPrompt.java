package ui;

import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

import java.util.ResourceBundle;

final class QuitPrompt {
    private QuitPrompt() {
    }

    static boolean confirm(ResourceBundle messages, Window owner) {
        ButtonType quit = new ButtonType(messages.getString("quit.confirm"), ButtonData.OK_DONE);
        ButtonType keepPlaying = new ButtonType(messages.getString("quit.keepPlaying"), ButtonData.CANCEL_CLOSE);
        Alert question = new Alert(AlertType.CONFIRMATION, messages.getString("quit.warning"), quit, keepPlaying);
        question.initOwner(owner);
        question.setTitle(messages.getString("quit.title"));
        question.setHeaderText(messages.getString("quit.header"));
        return question.showAndWait().filter(quit::equals).isPresent();
    }
}
