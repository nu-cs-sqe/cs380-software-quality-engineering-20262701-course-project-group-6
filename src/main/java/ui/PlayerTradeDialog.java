package ui;

import domain.GameSession;
import domain.PlayerColor;
import domain.ResourceCardType;
import domain.TradeOffer;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.text.MessageFormat;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.stream.Collectors;

final class PlayerTradeDialog extends Dialog<Void> {
    private static final int MAX_RESOURCE_CARDS = 19;
    private static final double GAP = 12;
    private static final double WIDTH = 520;
    private static final double HEIGHT = 440;
    private static final double QUANTITY_WIDTH = 90;
    private final GameSession game;
    private final ResourceBundle messages;
    private final Runnable refreshTurn;
    private final Consumer<String> showStatus;
    private final ComboBox<PlayerColor> partner = new ComboBox<>();
    private final Map<ResourceCardType, Spinner<Integer>> offered = new EnumMap<>(ResourceCardType.class);
    private final Map<ResourceCardType, Spinner<Integer>> requested = new EnumMap<>(ResourceCardType.class);
    private final Label summary = new Label();
    private final Label error = new Label();
    private final Button propose = new Button();
    private TradeOffer submitted;

    PlayerTradeDialog(GameSession game, ResourceBundle messages, Runnable refreshTurn, Consumer<String> showStatus) {
        this.game = game;
        this.messages = messages;
        this.refreshTurn = refreshTurn;
        this.showStatus = showStatus;
        setTitle(messages.getString("playerTrade.title"));
        setHeaderText(format("playerTrade.editor", colorName(game.getCurrentColor())));
        ButtonType cancel = new ButtonType(messages.getString("playerTrade.cancel"), ButtonData.CANCEL_CLOSE);
        getDialogPane().getButtonTypes().add(cancel);
        error.setTextFill(Color.web("#9a2425"));
        error.setWrapText(true);
        summary.setWrapText(true);
        showEditor();
        setOnHidden(event -> finishClosing());
    }

    private void showEditor() {
        partner.getItems().setAll(game.getTurnOrder().stream()
                .filter(color -> color != game.getCurrentColor()).collect(Collectors.toList()));
        partner.setPromptText(messages.getString("playerTrade.choosePartner"));
        partner.setCellFactory(list -> new PlayerCell(messages));
        partner.setButtonCell(new PlayerCell(messages));
        partner.valueProperty().addListener((value, before, after) -> updatePreview());
        propose.setText(messages.getString("playerTrade.propose"));
        propose.setDefaultButton(true);
        propose.setOnAction(event -> proposeOffer());
        setContent(new VBox(GAP, wrapped(messages.getString("playerTrade.partner")), partner,
                createQuantities(), wrapped(messages.getString("playerTrade.help")), summary, error, propose));
        updatePreview();
    }

    private GridPane createQuantities() {
        GridPane grid = new GridPane();
        grid.setHgap(GAP);
        grid.setVgap(GAP);
        grid.addRow(0, wrapped(messages.getString("playerTrade.resource")),
                wrapped(messages.getString("playerTrade.give")), wrapped(messages.getString("playerTrade.receive")));
        for (ResourceCardType type : ResourceCardType.values()) {
            Spinner<Integer> give = quantity(type, "playerTrade.give");
            Spinner<Integer> receive = quantity(type, "playerTrade.receive");
            offered.put(type, give);
            requested.put(type, receive);
            grid.addRow(type.ordinal() + 1, wrapped(resourceName(type)), give, receive);
        }
        return grid;
    }

    private Spinner<Integer> quantity(ResourceCardType type, String direction) {
        Spinner<Integer> spinner = new Spinner<>(0, MAX_RESOURCE_CARDS, 0);
        spinner.setPrefWidth(QUANTITY_WIDTH);
        spinner.setAccessibleText(format("playerTrade.quantity", resourceName(type), messages.getString(direction)));
        spinner.valueProperty().addListener((value, before, after) -> updatePreview());
        return spinner;
    }

    private void updatePreview() {
        Map<ResourceCardType, Integer> give = quantities(offered);
        Map<ResourceCardType, Integer> receive = quantities(requested);
        summary.setText(format("playerTrade.preview", resources(give), resources(receive)));
        propose.setDisable(partner.getValue() == null || give.isEmpty() || receive.isEmpty()
                || !Collections.disjoint(give.keySet(), receive.keySet()));
    }

    private Map<ResourceCardType, Integer> quantities(Map<ResourceCardType, Spinner<Integer>> controls) {
        Map<ResourceCardType, Integer> quantities = new EnumMap<>(ResourceCardType.class);
        controls.forEach((type, spinner) -> {
            if (spinner.getValue() > 0) {
                quantities.put(type, spinner.getValue());
            }
        });
        return quantities;
    }

    private void proposeOffer() {
        try {
            game.offerTrade(game.getCurrentColor(), partner.getValue(), quantities(offered), quantities(requested));
            submitted = game.getPendingTrade().orElseThrow();
            showResponse();
            refreshTurn.run();
        } catch (IllegalArgumentException | IllegalStateException rejected) {
            error.setText(messages.getString("playerTrade.invalidOffer"));
        }
    }

    private void showResponse() {
        setHeaderText(format("playerTrade.handoff", colorName(submitted.getTradingPartner())));
        String give = format("playerTrade.terms", colorName(submitted.getOfferingPlayer()),
                resources(submitted.getOfferedResources()), colorName(submitted.getTradingPartner()));
        String receive = format("playerTrade.terms", colorName(submitted.getTradingPartner()),
                resources(submitted.getRequestedResources()), colorName(submitted.getOfferingPlayer()));
        Button accept = new Button(messages.getString("playerTrade.accept"));
        accept.setOnAction(event -> acceptOffer());
        Button decline = new Button(messages.getString("playerTrade.decline"));
        decline.setOnAction(event -> {
            game.declineTrade(submitted.getTradingPartner(), submitted);
            showStatus.accept(messages.getString("playerTrade.declined"));
            close();
        });
        error.setText("");
        setContent(new VBox(GAP, wrapped(messages.getString("playerTrade.review")), wrapped(give), wrapped(receive),
                wrapped(messages.getString("playerTrade.privacy")), error, new HBox(GAP, accept, decline)));
    }

    private void acceptOffer() {
        try {
            game.acceptTrade(submitted.getTradingPartner(), submitted);
            showStatus.accept(messages.getString("playerTrade.completed"));
            close();
        } catch (IllegalArgumentException | IllegalStateException rejected) {
            error.setText(messages.getString("playerTrade.cannotAccept"));
        }
    }

    private void finishClosing() {
        game.getPendingTrade().filter(offer -> offer == submitted).ifPresent(offer -> {
            game.cancelTrade(offer.getOfferingPlayer(), offer);
            showStatus.accept(messages.getString("playerTrade.cancelled"));
        });
        refreshTurn.run();
    }

    private void setContent(VBox content) {
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportWidth(WIDTH);
        scroll.setPrefViewportHeight(HEIGHT);
        getDialogPane().setContent(scroll);
    }

    private String resources(Map<ResourceCardType, Integer> quantities) {
        if (quantities.isEmpty()) {
            return messages.getString("playerTrade.none");
        }
        return quantities.entrySet().stream()
                .map(entry -> format("playerTrade.amount", entry.getValue(), resourceName(entry.getKey())))
                .collect(Collectors.joining(messages.getString("order.separator")));
    }

    private Label wrapped(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        return label;
    }

    private String resourceName(ResourceCardType type) {
        return messages.getString("resource." + type.name());
    }

    private String colorName(PlayerColor color) {
        return messages.getString("color." + color.name());
    }

    private String format(String key, Object... arguments) {
        return new MessageFormat(messages.getString(key), messages.getLocale()).format(arguments);
    }

    private static final class PlayerCell extends ListCell<PlayerColor> {
        private final ResourceBundle messages;

        private PlayerCell(ResourceBundle messages) {
            this.messages = messages;
        }

        @Override
        protected void updateItem(PlayerColor color, boolean empty) {
            super.updateItem(color, empty);
            setText(empty || color == null ? "" : messages.getString("color." + color.name()));
        }
    }
}
