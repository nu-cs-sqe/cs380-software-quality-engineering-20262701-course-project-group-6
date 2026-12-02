package ui;

import domain.DevCardType;
import domain.GameSession;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

import java.text.MessageFormat;
import java.util.ResourceBundle;
import java.util.function.Consumer;

final class DevelopmentCardsDialog extends Dialog<Void> {
    private static final double GAP = 10;
    private static final double WIDTH = 440;
    private static final double HEIGHT = 470;
    private final GameSession game;
    private final ResourceBundle messages;

    DevelopmentCardsDialog(GameSession game, ResourceBundle messages, Consumer<DevCardType> play) {
        this.game = game;
        this.messages = messages;
        setTitle(messages.getString("dev.hand"));
        setHeaderText(format("dev.private", messages.getString("color." + game.getCurrentColor().name()),
                game.getVictoryPointCount(game.getCurrentColor()), game.getKnightsPlayed(game.getCurrentColor())));
        getDialogPane().getButtonTypes().add(new ButtonType(messages.getString("dev.close"), ButtonData.CANCEL_CLOSE));
        VBox cards = new VBox(GAP, wrapped(messages.getString("dev.rules")));
        for (DevCardType type : DevCardType.values()) {
            cards.getChildren().add(cardRow(type, play));
        }
        ScrollPane scroll = new ScrollPane(cards);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(WIDTH);
        scroll.setPrefViewportHeight(HEIGHT);
        getDialogPane().setContent(scroll);
    }

    private VBox cardRow(DevCardType type, Consumer<DevCardType> play) {
        int held = game.getDevCardCount(game.getCurrentColor(), type);
        int playable = game.getPlayableDevCardCount(type);
        Label count = wrapped(format("dev.count", messages.getString("dev." + type.name()), held, playable));
        count.setStyle("-fx-font-weight: bold;");
        VBox row = new VBox(GAP, count, wrapped(messages.getString("dev.description." + type.name())));
        row.setStyle("-fx-padding: 10; -fx-background-color: #fff8e7; -fx-background-radius: 8;");
        if (type != DevCardType.VICTORY_POINT) {
            Button button = new Button(format("dev.play", messages.getString("dev." + type.name())));
            button.setDisable(playable == 0);
            button.setOnAction(event -> {
                close();
                Platform.runLater(() -> play.accept(type));
            });
            row.getChildren().add(button);
        }
        return row;
    }

    private Label wrapped(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(WIDTH);
        return label;
    }

    private String format(String key, Object... arguments) {
        return new MessageFormat(messages.getString(key), messages.getLocale()).format(arguments);
    }
}
