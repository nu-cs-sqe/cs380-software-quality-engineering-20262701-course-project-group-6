package ui;

import domain.GameSession;
import domain.HarborType;
import domain.PlayerColor;
import domain.ResourceCardType;
import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;

import java.text.MessageFormat;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;

final class TradeDialog extends Dialog<Void> {
    static final int BANK_TRADE_RATE = 4;
    static final int GENERIC_HARBOR_RATE = 3;
    static final int SPECIFIC_HARBOR_RATE = 2;
    private static final double GAP = 10;
    private static final double DIALOG_WIDTH = 440;
    private static final String SELECTED_PORT_STYLE = "-fx-font-weight: bold; -fx-border-color: #a51f24; "
            + "-fx-border-width: 2; -fx-border-radius: 4;";

    @FunctionalInterface
    interface TradeAction {
        void apply(HarborType harborType, ResourceCardType giveResource, ResourceCardType receiveResource);
    }

    private final GameSession game;
    private final ResourceBundle messages;
    private final PlayerColor activeColor;
    private final Set<HarborType> ownedHarbors;
    private final ToggleGroup portGroup = new ToggleGroup();
    private final Map<HarborType, ToggleButton> portButtons = new EnumMap<>(HarborType.class);
    private final ComboBox<ResourceCardType> giveBox = new ComboBox<>();
    private final ComboBox<ResourceCardType> receiveBox = new ComboBox<>();
    private final Button confirm = new Button();

    TradeDialog(GameSession game, ResourceBundle messages, TradeAction onTrade) {
        this.game = game;
        this.messages = messages;
        this.activeColor = game.getCurrentColor();
        this.ownedHarbors = game.getBoard().getHarbors(activeColor);

        setTitle(messages.getString("trade.title"));
        setHeaderText(format("trade.header", messages.getString("color." + activeColor.name())));
        getDialogPane().getButtonTypes().add(
                new ButtonType(messages.getString("trade.cancel"), ButtonData.CANCEL_CLOSE));

        VBox content = new VBox(GAP,
                wrapped(messages.getString("trade.rules")),
                new Label(messages.getString("trade.portLabel")),
                createPortButtons(),
                new Label(messages.getString("trade.give")),
                configureGiveBox(),
                new Label(messages.getString("trade.receive")),
                configureReceiveBox(),
                configureConfirmButton(onTrade));
        content.setPrefWidth(DIALOG_WIDTH);
        getDialogPane().setContent(content);
        selectFirstEnabledPort();
        updateConfirmState();
    }

    private FlowPane createPortButtons() {
        FlowPane pane = new FlowPane(GAP, GAP);
        for (HarborType type : HarborType.values()) {
            ToggleButton button = new ToggleButton(messages.getString("trade.port." + type.name()));
            button.setToggleGroup(portGroup);
            button.setUserData(type);
            button.setDisable(!isPortOptionAvailable(type));
            portButtons.put(type, button);
            pane.getChildren().add(button);
        }
        portGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> onPortSelected());
        return pane;
    }

    private boolean isPortOptionAvailable(HarborType type) {
        if (type != HarborType.NONE && !ownedHarbors.contains(type)) {
            return false;
        }
        int rate = rateFor(type);
        Optional<ResourceCardType> fixedResource = fixedGiveResource(type);
        if (fixedResource.isPresent()) {
            ResourceCardType give = fixedResource.get();
            return game.getResourceCount(activeColor, give) >= rate && hasBankSupplyOtherThan(give);
        }
        for (ResourceCardType candidate : ResourceCardType.values()) {
            if (game.getResourceCount(activeColor, candidate) >= rate && hasBankSupplyOtherThan(candidate)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasBankSupplyOtherThan(ResourceCardType excluded) {
        for (ResourceCardType type : ResourceCardType.values()) {
            if (type != excluded && game.getBankResourceCount(type) > 0) {
                return true;
            }
        }
        return false;
    }

    private void selectFirstEnabledPort() {
        for (HarborType type : HarborType.values()) {
            ToggleButton button = portButtons.get(type);
            if (!button.isDisabled()) {
                button.setSelected(true);
                return;
            }
        }
    }

    private void onPortSelected() {
        updatePortButtonStyles();
        refreshGiveChoices();
        refreshReceiveChoices();
        updateConfirmState();
    }

    private void updatePortButtonStyles() {
        for (ToggleButton button : portButtons.values()) {
            button.setStyle(button.isSelected() ? SELECTED_PORT_STYLE : "");
        }
    }

    private ComboBox<ResourceCardType> configureGiveBox() {
        giveBox.setPrefWidth(DIALOG_WIDTH);
        giveBox.setCellFactory(list -> new ResourceChoiceCell(true));
        giveBox.setButtonCell(new ResourceChoiceCell(true));
        giveBox.valueProperty().addListener((obs, oldVal, newVal) -> {
            refreshReceiveChoices();
            updateConfirmState();
        });
        return giveBox;
    }

    private ComboBox<ResourceCardType> configureReceiveBox() {
        receiveBox.setPrefWidth(DIALOG_WIDTH);
        receiveBox.setCellFactory(list -> new ResourceChoiceCell(false));
        receiveBox.setButtonCell(new ResourceChoiceCell(false));
        receiveBox.valueProperty().addListener((obs, oldVal, newVal) -> updateConfirmState());
        return receiveBox;
    }

    private void refreshGiveChoices() {
        ResourceCardType previous = giveBox.getValue();
        giveBox.getItems().clear();
        Optional<HarborType> selectedPort = selectedPort();
        if (selectedPort.isEmpty()) {
            return;
        }
        int rate = rateFor(selectedPort.get());
        Optional<ResourceCardType> fixed = fixedGiveResource(selectedPort.get());
        if (fixed.isPresent()) {
            giveBox.getItems().add(fixed.get());
            giveBox.setValue(fixed.get());
            return;
        }
        for (ResourceCardType type : ResourceCardType.values()) {
            if (game.getResourceCount(activeColor, type) >= rate && hasBankSupplyOtherThan(type)) {
                giveBox.getItems().add(type);
            }
        }
        if (giveBox.getItems().contains(previous)) {
            giveBox.setValue(previous);
        } else if (!giveBox.getItems().isEmpty()) {
            giveBox.setValue(giveBox.getItems().get(0));
        }
    }

    private void refreshReceiveChoices() {
        ResourceCardType previous = receiveBox.getValue();
        ResourceCardType chosenGive = giveBox.getValue();
        receiveBox.getItems().clear();
        for (ResourceCardType type : ResourceCardType.values()) {
            if (type != chosenGive && game.getBankResourceCount(type) > 0) {
                receiveBox.getItems().add(type);
            }
        }
        if (receiveBox.getItems().contains(previous)) {
            receiveBox.setValue(previous);
        } else if (!receiveBox.getItems().isEmpty()) {
            receiveBox.setValue(receiveBox.getItems().get(0));
        }
    }

    private Button configureConfirmButton(TradeAction onTrade) {
        confirm.setText(messages.getString("trade.confirm"));
        confirm.setDefaultButton(true);
        confirm.setOnAction(event -> confirmTrade(onTrade));
        return confirm;
    }

    private void updateConfirmState() {
        Optional<HarborType> port = selectedPort();
        ResourceCardType give = giveBox.getValue();
        ResourceCardType receive = receiveBox.getValue();
        boolean valid = port.isPresent() && give != null && receive != null && give != receive;
        confirm.setDisable(!valid);
    }

    private void confirmTrade(TradeAction onTrade) {
        Optional<HarborType> port = selectedPort();
        ResourceCardType give = giveBox.getValue();
        ResourceCardType receive = receiveBox.getValue();
        close();
        port.ifPresent(selectedHarbor ->
                Platform.runLater(() -> onTrade.apply(selectedHarbor, give, receive)));
    }

    private Optional<HarborType> selectedPort() {
        return Optional.ofNullable(portGroup.getSelectedToggle())
                .map(toggle -> (HarborType) toggle.getUserData());
    }

    private int rateFor(HarborType type) {
        if (type == HarborType.NONE) {
            return BANK_TRADE_RATE;
        }
        return type == HarborType.GENERIC_THREE_FOR_ONE ? GENERIC_HARBOR_RATE : SPECIFIC_HARBOR_RATE;
    }

    private Optional<ResourceCardType> fixedGiveResource(HarborType type) {
        switch (type) {
            case LUMBER_TWO_FOR_ONE:
                return Optional.of(ResourceCardType.LUMBER);
            case BRICK_TWO_FOR_ONE:
                return Optional.of(ResourceCardType.BRICK);
            case WOOL_TWO_FOR_ONE:
                return Optional.of(ResourceCardType.WOOL);
            case GRAIN_TWO_FOR_ONE:
                return Optional.of(ResourceCardType.GRAIN);
            case ORE_TWO_FOR_ONE:
                return Optional.of(ResourceCardType.ORE);
            case NONE:
            case GENERIC_THREE_FOR_ONE:
                return Optional.empty();
            default:
                throw new IllegalArgumentException("Unexpected harbor type: " + type);
        }
    }

    private Label wrapped(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(DIALOG_WIDTH);
        return label;
    }

    private String format(String key, Object... arguments) {
        return new MessageFormat(messages.getString(key), messages.getLocale()).format(arguments);
    }

    private final class ResourceChoiceCell extends ListCell<ResourceCardType> {
        private final boolean showingPlayerHand;

        private ResourceChoiceCell(boolean showingPlayerHand) {
            this.showingPlayerHand = showingPlayerHand;
        }

        @Override
        protected void updateItem(ResourceCardType type, boolean empty) {
            super.updateItem(type, empty);
            if (empty || type == null) {
                setText("");
                return;
            }
            String name = messages.getString("resource." + type.name());
            if (showingPlayerHand) {
                setText(format("trade.held", name, game.getResourceCount(activeColor, type)));
            } else {
                setText(format("trade.bankAvailable", name, game.getBankResourceCount(type)));
            }
        }
    }
}