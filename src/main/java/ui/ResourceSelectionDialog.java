package ui;

import domain.DevCardType;
import domain.GameSession;
import domain.ResourceCardType;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.VBox;

import java.text.MessageFormat;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Consumer;

final class ResourceSelectionDialog extends Dialog<Void> {
    private static final double GAP = 12;
    private static final double WIDTH = 360;
    private final GameSession game;
    private final ResourceBundle messages;
    private final DevCardType card;
    private final ComboBox<ResourceCardType> first = new ComboBox<>();
    private final ComboBox<ResourceCardType> second = new ComboBox<>();
    private final Button confirm = new Button();

    ResourceSelectionDialog(GameSession game, DevCardType card, ResourceBundle messages,
            Consumer<List<ResourceCardType>> select) {
        this.game = game;
        this.card = card;
        this.messages = messages;
        setTitle(messages.getString("dev." + card.name()));
        setHeaderText(messages.getString("dev.choose." + card.name()));
        getDialogPane().getButtonTypes().add(new ButtonType(messages.getString("dev.cancel"), ButtonData.CANCEL_CLOSE));
        VBox content = new VBox(GAP, new Label(messages.getString("dev.first")), prepare(first));
        if (card == DevCardType.YEAR_OF_PLENTY) {
            content.getChildren().addAll(new Label(messages.getString("dev.second")), prepare(second));
        }
        confirm.setText(messages.getString("dev.confirm"));
        confirm.setDefaultButton(true);
        confirm.setOnAction(event -> confirmSelection(select));
        content.getChildren().add(confirm);
        getDialogPane().setContent(content);
        updateConfirm();
    }

    private ComboBox<ResourceCardType> prepare(ComboBox<ResourceCardType> choice) {
        for (ResourceCardType type : ResourceCardType.values()) {
            if (card == DevCardType.MONOPOLY || game.getBankResourceCount(type) > 0) {
                choice.getItems().add(type);
            }
        }
        choice.setCellFactory(list -> new ResourceCell(messages, game, card));
        choice.setButtonCell(new ResourceCell(messages, game, card));
        choice.setPrefWidth(WIDTH);
        choice.valueProperty().addListener((value, before, after) -> updateConfirm());
        return choice;
    }

    private void updateConfirm() {
        confirm.setDisable(!hasValidSelection());
    }

    private boolean hasValidSelection() {
        if (first.getValue() == null) {
            return false;
        }
        if (card == DevCardType.MONOPOLY) {
            return true;
        }
        if (second.getValue() == null) {
            return false;
        }
        return first.getValue() != second.getValue() || game.getBankResourceCount(first.getValue()) >= 2;
    }

    private void confirmSelection(Consumer<List<ResourceCardType>> select) {
        List<ResourceCardType> chosen = card == DevCardType.MONOPOLY
                ? List.of(first.getValue()) : List.of(first.getValue(), second.getValue());
        close();
        Platform.runLater(() -> select.accept(chosen));
    }

    private static final class ResourceCell extends ListCell<ResourceCardType> {
        private final ResourceBundle messages;
        private final GameSession game;
        private final DevCardType card;

        private ResourceCell(ResourceBundle messages, GameSession game, DevCardType card) {
            this.messages = messages;
            this.game = game;
            this.card = card;
        }

        @Override
        protected void updateItem(ResourceCardType type, boolean empty) {
            super.updateItem(type, empty);
            setText(empty || type == null ? "" : resourceName(type));
        }

        private String resourceName(ResourceCardType type) {
            String name = messages.getString("resource." + type.name());
            if (card == DevCardType.YEAR_OF_PLENTY) {
                return new MessageFormat(messages.getString("dev.available"), messages.getLocale())
                        .format(new Object[] {name, game.getBankResourceCount(type)});
            }
            return name;
        }
    }
}
