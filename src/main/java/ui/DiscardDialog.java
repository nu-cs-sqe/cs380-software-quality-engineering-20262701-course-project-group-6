package ui;

import domain.GameSession;
import domain.PlayerColor;
import domain.ResourceCardType;
import javafx.event.ActionEvent;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.WindowEvent;

import java.text.MessageFormat;
import java.util.Map;
import java.util.ResourceBundle;

final class DiscardDialog extends Dialog<Map<ResourceCardType, Integer>> {
    private static final double GAP = 10;

    private final ResourceBundle messages;
    private final int owed;
    private final DiscardChoice choice;
    private final Label selected = new Label();
    private final ButtonType confirm;
    private boolean confirmed;

    DiscardDialog(GameSession game, PlayerColor color, int owed, ResourceBundle messages) {
        this.messages = messages;
        this.owed = owed;
        choice = new DiscardChoice(owed);
        String name = messages.getString("color." + color.name());
        int held = 0;
        for (ResourceCardType type : ResourceCardType.values()) {
            held += game.getResourceCount(color, type);
        }
        setTitle(messages.getString("robber.discard.title"));
        setHeaderText(MessageFormat.format(messages.getString("robber.discard.header"), name, held, owed));
        confirm = new ButtonType(messages.getString("robber.discard.confirm"), ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().setAll(confirm);
        Label required = new Label(messages.getString("robber.discard.required"));
        required.setWrapText(true);
        getDialogPane().setContent(new VBox(GAP, createPickers(game, color), selected, required));
        configureConfirmation();
        updateSelected();
    }

    private void configureConfirmation() {
        setOnShown(event -> getDialogPane().getScene().getWindow()
                .addEventFilter(WindowEvent.WINDOW_CLOSE_REQUEST, WindowEvent::consume));
        getDialogPane().lookupButton(confirm).addEventFilter(ActionEvent.ACTION, event -> confirmed = true);
        setOnCloseRequest(event -> {
            if (!confirmed) {
                event.consume();
            }
        });
        setResultConverter(button -> choice.chosenCards().orElse(null));
    }

    private GridPane createPickers(GameSession game, PlayerColor color) {
        GridPane grid = new GridPane();
        grid.setHgap(GAP);
        grid.setVgap(GAP);
        int row = 0;
        for (ResourceCardType type : ResourceCardType.values()) {
            int count = game.getResourceCount(color, type);
            if (count > 0) {
                Spinner<Integer> picker = new Spinner<>(0, count, 0);
                picker.valueProperty().addListener((value, before, after) -> {
                    choice.pick(type, after);
                    updateSelected();
                });
                Label held = new Label(MessageFormat.format(messages.getString("robber.discard.held"), count));
                grid.addRow(row, new Label(messages.getString("resource." + type.name())), picker, held);
                row++;
            }
        }
        return grid;
    }

    private void updateSelected() {
        selected.setText(MessageFormat.format(messages.getString("robber.discard.selected"),
                choice.getPickedCount(), owed));
        getDialogPane().lookupButton(confirm).setDisable(!choice.isComplete());
    }
}
