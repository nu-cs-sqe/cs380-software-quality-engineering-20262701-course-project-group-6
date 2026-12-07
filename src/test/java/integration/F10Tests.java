package integration;

import domain.Bank;
import domain.DevCardType;
import domain.GameSession;
import domain.Player;
import domain.PlayerColor;
import domain.ResourceCardType;
import domain.TradeOffer;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class F10Tests {
    private GameSession game;
    private TradeOffer offer;
    private List<Object> before;
    private List<Object> outsideBefore;
    private final Map<PlayerColor, Map<ResourceCardType, Integer>> handsBefore = new EnumMap<>(PlayerColor.class);

    @Given("a player-trading game for {int} players after rolling")
    public void readyGame(int count) {
        createGame(count);
        game.rollDice();
        remember();
    }

    @Given("a player-trading game before rolling")
    public void beforeRolling() {
        createGame(3);
        remember();
    }

    @Given("a player-trading game with WHITE declared the winner")
    public void finishedGame() {
        readyGame(3);
        buyVictoryCards();
        finishWinningBuilds();
        assertEquals(PlayerColor.WHITE, game.getWinner().orElseThrow());
        remember();
    }

    @When("WHITE proposes 2 BRICK and 1 GRAIN for BLUE's 1 LUMBER and 1 ORE")
    public void proposeMultipleResources() {
        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 2, ResourceCardType.GRAIN, 1),
                Map.of(ResourceCardType.LUMBER, 1, ResourceCardType.ORE, 1));
        offer = game.getPendingTrade().orElseThrow();
    }

    @When("WHITE offers {int} BRICK for {int} ORE from BLUE")
    public void propose(int give, int receive) {
        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, give), Map.of(ResourceCardType.ORE, receive));
        offer = game.getPendingTrade().orElseThrow();
    }

    @Then("the player offer is pending and no game state has changed")
    public void noTransferOnProposal() {
        assertSame(offer, game.getPendingTrade().orElseThrow());
        assertEquals(before, state());
    }

    @When("BLUE accepts the player offer")
    public void accept() {
        game.acceptTrade(PlayerColor.BLUE, offer);
    }

    @Then("exactly the agreed player resources have been exchanged")
    public void checkExchange() {
        for (PlayerColor color : List.of(PlayerColor.WHITE, PlayerColor.BLUE)) {
            for (ResourceCardType type : ResourceCardType.values()) {
                int change = offer.getRequestedResources().getOrDefault(type, 0)
                        - offer.getOfferedResources().getOrDefault(type, 0);
                int expected = handsBefore.get(color).get(type) + (color == PlayerColor.WHITE ? change : -change);
                assertEquals(expected, game.getResourceCount(color, type));
            }
        }
        assertTrue(game.getPendingTrade().isEmpty());
    }

    @Then("the bank, deck, other players, pieces, points and current turn are unchanged")
    public void checkOutsideTrade() {
        assertEquals(outsideBefore, outsideState());
    }

    @When("BLUE tries to accept that player offer again")
    public void repeatedAcceptance() {
        before = state();
        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, offer));
    }

    @Then("the repeated response leaves the game unchanged")
    public void unchangedAfterRepeatedResponse() {
        assertEquals(before, state());
        assertTrue(game.getPendingTrade().isEmpty());
    }

    @When("the player offer is {word}")
    public void closeOffer(String response) {
        if (response.equals("declined")) {
            game.declineTrade(PlayerColor.BLUE, offer);
        } else if (response.equals("cancelled")) {
            game.cancelTrade(PlayerColor.WHITE, offer);
        } else {
            throw new IllegalArgumentException("Unknown response " + response);
        }
    }

    @Then("the offer is closed and all game state is unchanged")
    public void closedWithoutTransfer() {
        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, state());
    }

    @When("WHITE ends the turn after the closed offer")
    public void endAfterClosing() {
        game.endTurn();
    }

    @Then("BLUE can roll the next normal turn")
    public void nextTurn() {
        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
        assertFalse(game.hasRolledThisTurn());
        game.rollDice();
        assertTrue(game.hasRolledThisTurn());
    }

    @When("WHITE offers more BRICK than they hold to BLUE")
    public void insufficientOfferingHand() {
        int tooMany = game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK) + 1;
        assertThrows(IllegalStateException.class, () -> propose(tooMany, 1));
    }

    @When("BLUE attempts the unaffordable player exchange")
    public void insufficientPartnerHand() {
        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, offer));
    }

    @Then("the pending offer and all game state are unchanged")
    public void retainedAfterShortage() {
        assertSame(offer, game.getPendingTrade().orElseThrow());
        assertEquals(before, state());
    }

    @When("WHITE cancels and replaces it with 2 BRICK for 1 ORE")
    public void revise() {
        TradeOffer old = offer;
        game.cancelTrade(PlayerColor.WHITE, old);
        propose(2, 1);
        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, old));
    }

    @Then("the old offer cannot accept the revised terms")
    public void freshConsentRequired() {
        assertSame(offer, game.getPendingTrade().orElseThrow());
        assertEquals(before, state());
    }

    @When("WHITE tries to offer a player trade before rolling")
    public void tryBeforeRolling() {
        assertThrows(IllegalStateException.class, () -> propose(1, 1));
    }

    @When("BLUE offers a player trade to ORANGE during WHITE's turn")
    public void tryInactivePlayers() {
        assertThrows(IllegalStateException.class, () -> game.offerTrade(PlayerColor.BLUE, PlayerColor.ORANGE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.GRAIN, 1)));
    }

    @When("WHITE attempts another player offer")
    public void tryAfterWinning() {
        assertThrows(IllegalStateException.class, () -> propose(1, 1));
    }

    @Then("the rejected player offer leaves all game state unchanged")
    public void rejectedUnchanged() {
        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, state());
    }

    private void createGame(int count) {
        game = new GameSession(count, new Random(7), SeededDice.rolling(3, 3));
        game.rollForStartingOrder();
        for (PlayerColor color : List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE, PlayerColor.RED)
                .subList(0, count)) {
            game.pickColor(color);
        }
    }

    private void remember() {
        before = state();
        outsideBefore = outsideState();
        for (PlayerColor color : game.getTurnOrder()) {
            Map<ResourceCardType, Integer> hand = new EnumMap<>(ResourceCardType.class);
            for (ResourceCardType type : ResourceCardType.values()) {
                hand.put(type, game.getResourceCount(color, type));
            }
            handsBefore.put(color, hand);
        }
    }

    private List<Object> state() {
        List<Object> state = outsideState();
        for (PlayerColor color : game.getTurnOrder()) {
            for (ResourceCardType type : ResourceCardType.values()) {
                state.add(game.getResourceCount(color, type));
            }
        }
        return state;
    }

    private List<Object> outsideState() {
        List<Object> state = new ArrayList<>(List.of(game.getCurrentColor(), game.getTurnOrder(),
                game.hasRolledThisTurn(), game.getWinner(), game.getDevelopmentCardsRemaining()));
        for (PlayerColor color : game.getTurnOrder()) {
            state.add(game.getVictoryPointCount(color));
            state.add(game.getRoadsRemaining(color));
            state.add(game.getSettlementsRemaining(color));
            state.add(game.getCitiesRemaining(color));
            for (DevCardType type : DevCardType.values()) {
                state.add(game.getDevCardCount(color, type));
            }
        }
        addUninvolvedCards(state);
        return state;
    }

    private void addUninvolvedCards(List<Object> state) {
        for (ResourceCardType type : ResourceCardType.values()) {
            state.add(game.getBankResourceCount(type));
            for (PlayerColor color : game.getTurnOrder().subList(2, game.getTurnOrder().size())) {
                state.add(game.getResourceCount(color, type));
            }
        }
    }

    private void buyVictoryCards() {
        Player white = player(PlayerColor.WHITE);
        while (game.getDevCardCount(PlayerColor.WHITE, DevCardType.VICTORY_POINT) < 5) {
            for (ResourceCardType type : List.of(ResourceCardType.ORE, ResourceCardType.WOOL, ResourceCardType.GRAIN)) {
                fund(white, type, 1);
            }
            game.buyDevelopmentCard();
        }
    }

    private void finishWinningBuilds() {
        Player white = player(PlayerColor.WHITE);
        for (int node : game.getBoard().getCitySpots(PlayerColor.WHITE)) {
            fund(white, ResourceCardType.ORE, 3);
            fund(white, ResourceCardType.GRAIN, 2);
            game.buildCity(node);
        }
        while (game.getWinner().isEmpty() && game.getBoard().getSettlementSpots(PlayerColor.WHITE).isEmpty()) {
            fund(white, ResourceCardType.BRICK, 1);
            fund(white, ResourceCardType.LUMBER, 1);
            game.buildRoad(game.getBoard().getRoadSpots(PlayerColor.WHITE).iterator().next());
        }
        if (game.getWinner().isEmpty()) {
            for (ResourceCardType type : List.of(ResourceCardType.BRICK, ResourceCardType.LUMBER,
                    ResourceCardType.WOOL, ResourceCardType.GRAIN)) {
                fund(white, type, 1);
            }
            game.buildSettlement(game.getBoard().getSettlementSpots(PlayerColor.WHITE).iterator().next());
        }
    }

    // As in F7, obtain real collaborators; every fixture card is withdrawn from the actual bank.
    private void fund(Player player, ResourceCardType type, int amount) {
        int needed = amount - player.getResourceCount(type);
        if (needed > 0) {
            Bank bank = (Bank) collaborator("bank");
            bank.withdrawResource(type, needed);
            player.collectResource(type, needed);
        }
    }

    private Player player(PlayerColor color) {
        @SuppressWarnings("unchecked")
        Map<PlayerColor, Player> players = (Map<PlayerColor, Player>) collaborator("players");
        return players.get(color);
    }

    private Object collaborator(String name) {
        try {
            var field = GameSession.class.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(game);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }
}
