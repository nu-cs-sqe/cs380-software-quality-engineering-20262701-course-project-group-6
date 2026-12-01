package ui;

import domain.GameSession;
import domain.PlayerColor;
import domain.RobberStep;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;

import java.text.MessageFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;

final class BoardView extends BorderPane implements TurnListener {
    private static final double SCREEN_PADDING = 20;
    private static final double SECTION_SPACING = 14;
    private static final Color INK = Color.web("#352820");
    private static final Font TITLE_FONT = Font.font("System", FontWeight.BOLD, 23);

    private final GameSession game;
    private final ResourceBundle messages;
    private final BoardMap boardMap;
    private final TurnPanel turnPanel;

    BoardView(GameSession game, ResourceBundle messages, Runnable goBack) {
        this.game = game;
        this.messages = messages;
        setPadding(new Insets(SCREEN_PADDING));
        setStyle("-fx-background-color: #f5ecdc;");

        HBox header = createHeader(goBack);
        setTop(header);
        setMargin(header, new Insets(0, 0, SECTION_SPACING, 0));
        boardMap = new BoardMap(game.getBoard(), messages);
        setCenter(boardMap);
        turnPanel = new TurnPanel(game, messages, this);
        setRight(turnPanel);
        setMargin(turnPanel, new Insets(0, 0, 0, SECTION_SPACING));

        Label legend = new Label(messages.getString("board.startingResources"));
        legend.setTextFill(INK);
        legend.setWrapText(true);
        setBottom(legend);
        setAlignment(legend, Pos.CENTER);
        setMargin(legend, new Insets(SECTION_SPACING, 0, 0, 0));
    }

    @Override
    public void turnEnded() {
        boardMap.clearSpots();
    }

    @Override
    public void robberRolled() {
        String roller = colorName(game.getCurrentColor());
        turnPanel.showMessage(MessageFormat.format(messages.getString("robber.rolled"), roller));
        continueRobber();
    }

    private void continueRobber() {
        RobberStep step = game.getRobberStep();
        if (step == RobberStep.DISCARD) {
            discardNext();
        } else if (step == RobberStep.MOVE) {
            boardMap.showRobberSpots(this::moveRobber);
        } else if (step == RobberStep.STEAL) {
            steal(pickVictim(game.getStealTargets()));
        } else {
            boardMap.clearSpots();
            turnPanel.refresh();
            turnPanel.unlockTurn();
        }
    }

    private void discardNext() {
        Map<PlayerColor, Integer> owed = game.getDiscardsOwed();
        PlayerColor color = game.getTurnOrder().stream().filter(owed::containsKey).findFirst().orElseThrow();
        DiscardDialog dialog = new DiscardDialog(game, color, owed.get(color), messages);
        dialog.initOwner(getScene().getWindow());
        dialog.initModality(Modality.NONE);
        setDisable(true);
        dialog.showAndWait().ifPresent(cards -> game.discard(color, cards));
        setDisable(false);
        turnPanel.refresh();
        continueRobber();
    }

    private void moveRobber(int tileId) {
        game.moveRobber(tileId);
        if (game.getRobberStep() == RobberStep.NONE) {
            turnPanel.showMessage(MessageFormat.format(messages.getString("robber.nobody"),
                    colorName(game.getCurrentColor())));
        }
        continueRobber();
    }

    private PlayerColor pickVictim(Set<PlayerColor> targets) {
        if (targets.size() == 1) {
            return targets.iterator().next();
        }
        Dialog<PlayerColor> choice = new Dialog<>();
        choice.setTitle(messages.getString("robber.steal.title"));
        choice.setHeaderText(MessageFormat.format(messages.getString("robber.steal.header"),
                colorName(game.getCurrentColor())));
        Map<ButtonType, PlayerColor> buttons = new LinkedHashMap<>();
        game.getTurnOrder().stream().filter(targets::contains).forEach(color ->
                buttons.put(new ButtonType(colorName(color), ButtonData.OK_DONE), color));
        choice.getDialogPane().getButtonTypes().setAll(buttons.keySet());
        choice.setResultConverter(buttons::get);
        return choice.showAndWait().orElse(targets.iterator().next());
    }

    private void steal(PlayerColor victim) {
        game.steal(victim);
        turnPanel.showMessage(MessageFormat.format(messages.getString("robber.stole"),
                colorName(game.getCurrentColor()), colorName(victim)));
        continueRobber();
    }

    private String colorName(PlayerColor color) {
        return messages.getString("color." + color.name());
    }

    @Override
    public void chooseBuild(BuildMode mode) {
        String piece = messages.getString("piece." + mode.name());
        if (piecesLeft(mode) == 0) {
            boardMap.clearSpots();
            turnPanel.showMessage(MessageFormat.format(messages.getString("build.noPieces"),
                    messages.getString("pieces." + mode.name())));
        } else if (boardMap.showSpots(mode, game.getCurrentColor(), spot -> build(mode, spot))) {
            turnPanel.showMessage(MessageFormat.format(messages.getString("build.pick"), piece));
        } else {
            String noSpots = MessageFormat.format(messages.getString("build.noSpots"), piece);
            turnPanel.showMessage(MessageFormat.format(messages.getString("build.withTip"), noSpots,
                    messages.getString("build.tip." + mode.name())));
        }
    }

    // The board offers only legal spots, and chooseBuild already checked for a piece, so a failed build means the
    // player is short of cards.
    private void build(BuildMode mode, int spot) {
        PlayerColor builder = game.getCurrentColor();
        String piece = messages.getString("piece." + mode.name());
        try {
            if (mode == BuildMode.ROAD) {
                game.buildRoad(spot);
            } else if (mode == BuildMode.SETTLEMENT) {
                game.buildSettlement(spot);
            } else {
                game.buildCity(spot);
            }
            turnPanel.showMessage(MessageFormat.format(messages.getString("build.built"), colorName(builder), piece));
        } catch (IllegalStateException error) {
            turnPanel.showMessage(MessageFormat.format(messages.getString("build.noCards"), piece,
                    messages.getString("build.cost." + mode.name())));
        }
        boardMap.clearSpots();
        turnPanel.refresh();
    }

    private int piecesLeft(BuildMode mode) {
        PlayerColor color = game.getCurrentColor();
        if (mode == BuildMode.ROAD) {
            return game.getRoadsRemaining(color);
        }
        return mode == BuildMode.SETTLEMENT ? game.getSettlementsRemaining(color) : game.getCitiesRemaining(color);
    }

    private HBox createHeader(Runnable goBack) {
        Button back = new Button(messages.getString("board.back"));
        back.setOnAction(event -> goBack.run());

        Label title = new Label(messages.getString("board.title"));
        title.setFont(TITLE_FONT);
        title.setTextFill(INK);
        title.setWrapText(true);
        HBox header = new HBox(SECTION_SPACING, back, title);
        header.setAlignment(Pos.CENTER_LEFT);
        return header;
    }
}
