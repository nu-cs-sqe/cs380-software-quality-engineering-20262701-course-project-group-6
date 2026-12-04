package ui;

import domain.GameSession;
import domain.PlayerColor;
import domain.ResourceCardType;
import domain.SetupStep;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Function;
import java.util.stream.Collectors;

final class SetupPlacementView extends BorderPane {
    private static final double SCREEN_PADDING = 20;
    private static final double PANEL_PADDING = 16;
    private static final double PANEL_WIDTH = 380;
    private static final double SPACING = 14;
    private static final Font TITLE_FONT = Font.font("System", FontWeight.BOLD, 22);
    private static final Font TURN_FONT = Font.font("System", FontWeight.BOLD, 18);

    private final GameSession game;
    private final ResourceBundle messages;
    private final Runnable startPlaying;
    private final BoardMap boardMap;
    private final Label turn = new Label();
    private final Label instruction = new Label();
    private final Label pieces = new Label();
    private final Label resources = new Label();
    private final Label bank = new Label();
    private final Label error = new Label();

    SetupPlacementView(GameSession game, ResourceBundle messages, Runnable startPlaying, Runnable goBack) {
        this.game = game;
        this.messages = messages;
        this.startPlaying = startPlaying;
        setPadding(new Insets(SCREEN_PADDING));
        setStyle("-fx-background-color: #f5ecdc;");
        boardMap = new BoardMap(game.getBoard(), messages);
        setCenter(boardMap);
        ScrollPane scroll = new ScrollPane(createPanel(goBack));
        scroll.setFitToWidth(true);
        scroll.setPrefWidth(PANEL_WIDTH);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        setRight(scroll);
        setMargin(scroll, new Insets(0, 0, 0, SPACING));
        refresh();
    }

    private VBox createPanel(Runnable goBack) {
        Label title = label(messages.getString("setupPlacement.title"));
        title.setFont(TITLE_FONT);
        turn.setFont(TURN_FONT);
        error.setTextFill(Color.web("#9a2425"));
        List.of(turn, instruction, pieces, resources, bank, error).forEach(item -> item.setWrapText(true));
        Button cancel = new Button(messages.getString("setup.cancel"));
        cancel.setOnAction(event -> goBack.run());
        VBox panel = new VBox(SPACING, title, turn, instruction, label(placementOrder()),
                label(messages.getString("setupPlacement.help")), pieces, resources, bank, error, cancel);
        panel.setPadding(new Insets(PANEL_PADDING));
        panel.setStyle("-fx-background-color: #fff8e7; -fx-border-color: #c5a15b; "
                + "-fx-background-radius: 12; -fx-border-radius: 12;");
        return panel;
    }

    private void refresh() {
        if (game.getSetupStep() == SetupStep.COMPLETE) {
            boardMap.clearSpots();
            startPlaying.run();
            return;
        }
        PlayerColor color = game.getCurrentColor();
        turn.setText(format("setupPlacement.turn", game.getSetupRound(), colorName(color)));
        instruction.setText(messages.getString("setupPlacement." + game.getSetupStep().name()));
        pieces.setText(format("setupPlacement.pieces", game.getSettlementsRemaining(color),
                game.getCitiesRemaining(color), game.getRoadsRemaining(color), game.getVictoryPointCount(color)));
        resources.setText(format("setupPlacement.resources",
                resourceCounts(type -> game.getResourceCount(color, type))));
        bank.setText(format("setupPlacement.bank", resourceCounts(game::getBankResourceCount)));
        error.setText("");
        if (game.getSetupStep() == SetupStep.SETTLEMENT) {
            boardMap.showSpots(BuildMode.SETTLEMENT, game.getSetupSettlementSpots(), this::place);
        } else {
            boardMap.showSpots(BuildMode.ROAD, game.getSetupRoadSpots(), this::place);
        }
    }

    private void place(int spot) {
        try {
            PlayerColor color = game.getCurrentColor();
            if (game.getSetupStep() == SetupStep.SETTLEMENT) {
                game.placeSetupSettlement(color, spot);
            } else {
                game.placeSetupRoad(color, spot);
            }
        } catch (IllegalArgumentException | IllegalStateException rejected) {
            refresh();
            error.setText(messages.getString("setupPlacement.error"));
            return;
        }
        refresh();
    }

    private String placementOrder() {
        List<PlayerColor> order = new ArrayList<>(game.getTurnOrder());
        List<PlayerColor> reverse = new ArrayList<>(order);
        Collections.reverse(reverse);
        order.addAll(reverse);
        String names = order.stream().map(this::colorName)
                .collect(Collectors.joining(messages.getString("order.separator")));
        return format("setupPlacement.order", names);
    }

    private String resourceCounts(Function<ResourceCardType, Integer> count) {
        return Arrays.stream(ResourceCardType.values())
                .map(type -> format("setupPlacement.resource", messages.getString("resource." + type.name()),
                        count.apply(type)))
                .collect(Collectors.joining(messages.getString("order.separator")));
    }

    private String colorName(PlayerColor color) {
        return messages.getString("color." + color.name());
    }

    private String format(String key, Object... values) {
        return new MessageFormat(messages.getString(key), messages.getLocale()).format(values);
    }

    private Label label(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        return label;
    }
}
