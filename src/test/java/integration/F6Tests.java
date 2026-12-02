package integration;

import domain.DevCardType;
import domain.DevelopmentDeck;
import domain.Dice;
import domain.GameSession;
import domain.PlayerColor;
import domain.ResourceCardType;
import domain.RobberStep;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class F6Tests {
    private final Random diceRandom = new Random(0);
    private GameSession game;
    private Map<ResourceCardType, Integer> bankBefore;
    private int whiteBefore;
    private int orangeBefore;
    private final Map<ResourceCardType, Integer> handBefore = new EnumMap<>(ResourceCardType.class);
    private ResourceCardType secondChoice;
    private int totalOreBefore;
    private int roadsBefore;

    @Given("a development-card game with {word} on top and WHITE ready to buy")
    public void readyToBuy(String type) {
        DevCardType top = DevCardType.valueOf(type);
        long seed = 0;
        while (new DevelopmentDeck(new Random(seed)).draw() != top) {
            seed++;
        }
        game = new GameSession(3, new Random(seed), new Dice(diceRandom));
        game.rollForStartingOrder();
        for (PlayerColor color : List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE)) {
            game.pickColor(color);
        }
        turn(8);
        turn(5);
        turn(12);
        roll(2);
        bankBefore = bankCounts();
    }

    @When("WHITE buys the top development card")
    public void buyTopCard() {
        game.buyDevelopmentCard();
    }

    @Then("the development deck has {int} cards left and WHITE holds {int} {word}")
    public void checkDevelopmentCards(int remaining, int held, String type) {
        assertEquals(remaining, game.getDevelopmentCardsRemaining());
        assertEquals(held, game.getDevCardCount(PlayerColor.WHITE, DevCardType.valueOf(type)));
    }

    @Then("the purchase returns one ore, wool, and grain to the bank")
    public void checkPurchasePayment() {
        for (ResourceCardType type : List.of(ResourceCardType.ORE, ResourceCardType.WOOL, ResourceCardType.GRAIN)) {
            assertEquals(bankBefore.get(type) + 1, game.getBankResourceCount(type));
        }
    }

    @When("WHITE tries to play the newly bought Knight")
    public void tryNewKnight() {
        assertThrows(IllegalStateException.class, game::playKnight);
    }

    @Then("the Knight is retained and the robber has not moved")
    public void checkNewKnightRetained() {
        assertEquals(1, game.getDevCardCount(PlayerColor.WHITE, DevCardType.KNIGHT));
        assertEquals(0, game.getKnightsPlayed(PlayerColor.WHITE));
        assertEquals(RobberStep.NONE, game.getRobberStep());
        assertEquals(9, game.getBoard().getRobberTileId());
    }

    @Given("a development-card game with a mature {word} for WHITE")
    public void matureCard(String type) {
        readyToBuy(type);
        game.buyDevelopmentCard();
        game.endTurn();
        turn(2);
        turn(2);
        assertEquals(1, game.getPlayableDevCardCount(DevCardType.valueOf(type)));
    }

    @Given("the development-card players collect enough resources to exceed seven")
    public void collectAboveSeven() {
        for (int turn = 0; turn < 6; turn++) {
            turn(6);
        }
        assertTrue(total(PlayerColor.WHITE) > 7);
        whiteBefore = total(PlayerColor.WHITE);
        orangeBefore = total(PlayerColor.ORANGE);
    }

    @When("WHITE plays the mature Knight before rolling")
    public void playKnightBeforeRolling() {
        assertFalse(game.hasRolledThisTurn());
        game.playKnight();
    }

    @Then("the Knight counts toward the army and nobody owes discards")
    public void checkKnightArmyAndDiscards() {
        assertEquals(1, game.getKnightsPlayed(PlayerColor.WHITE));
        assertEquals(RobberStep.MOVE, game.getRobberStep());
        assertEquals(Map.of(), game.getDiscardsOwed());
        assertEquals(whiteBefore, total(PlayerColor.WHITE));
        assertEquals(orangeBefore, total(PlayerColor.ORANGE));
    }

    @When("WHITE resolves the Knight by moving to hex 2 and robbing ORANGE")
    public void resolveKnight() {
        game.moveRobber(2);
        game.steal(PlayerColor.ORANGE);
    }

    @Then("the Knight has transferred one card and rolling is still available")
    public void checkKnightTransfer() {
        assertEquals(whiteBefore + 1, total(PlayerColor.WHITE));
        assertEquals(orangeBefore - 1, total(PlayerColor.ORANGE));
        assertEquals(RobberStep.NONE, game.getRobberStep());
        assertFalse(game.hasRolledThisTurn());
        roll(2);
        game.endTurn();
        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
    }

    @When("WHITE uses Year of Plenty to take ORE and {word}")
    public void playYearOfPlenty(String second) {
        secondChoice = ResourceCardType.valueOf(second);
        bankBefore = bankCounts();
        for (ResourceCardType type : ResourceCardType.values()) {
            handBefore.put(type, game.getResourceCount(PlayerColor.WHITE, type));
        }
        game.playYearOfPlenty(ResourceCardType.ORE, secondChoice);
    }

    @Then("WHITE gains exactly those two bank resources")
    public void checkYearOfPlentyTransfers() {
        for (ResourceCardType type : ResourceCardType.values()) {
            int expected = (type == ResourceCardType.ORE ? 1 : 0) + (type == secondChoice ? 1 : 0);
            assertEquals(handBefore.get(type) + expected, game.getResourceCount(PlayerColor.WHITE, type));
            assertEquals(bankBefore.get(type) - expected, game.getBankResourceCount(type));
        }
    }

    @When("WHITE uses Monopoly to collect ORE after rolling")
    public void playMonopoly() {
        roll(2);
        bankBefore = bankCounts();
        totalOreBefore = game.getTurnOrder().stream()
                .mapToInt(color -> game.getResourceCount(color, ResourceCardType.ORE)).sum();
        game.playMonopoly(ResourceCardType.ORE);
    }

    @Then("every opponent has given WHITE all their ore and the bank is unchanged")
    public void checkMonopolyTransfers() {
        assertEquals(totalOreBefore, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
        assertEquals(0, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.ORE));
        assertEquals(0, game.getResourceCount(PlayerColor.ORANGE, ResourceCardType.ORE));
        assertEquals(bankBefore, bankCounts());
    }

    @When("WHITE uses Road Building to place two legal roads")
    public void playRoadBuilding() {
        for (ResourceCardType type : ResourceCardType.values()) {
            handBefore.put(type, game.getResourceCount(PlayerColor.WHITE, type));
        }
        bankBefore = bankCounts();
        roadsBefore = game.getRoadsRemaining(PlayerColor.WHITE);
        game.playRoadBuilding();
        assertThrows(IllegalStateException.class, game::rollDice);
        for (int road = 0; road < 2; road++) {
            int edgeId = game.getBoard().getRoadSpots(PlayerColor.WHITE).iterator().next();
            game.placeFreeRoad(edgeId);
            assertEquals(PlayerColor.WHITE, game.getBoard().getEdges().get(edgeId).getRoadColor().orElseThrow());
        }
    }

    @Then("WHITE has spent two road pieces and no resources")
    public void checkFreeRoads() {
        assertEquals(roadsBefore - 2, game.getRoadsRemaining(PlayerColor.WHITE));
        assertEquals(0, game.getFreeRoadsRemaining());
        for (ResourceCardType type : ResourceCardType.values()) {
            assertEquals(handBefore.get(type).intValue(), game.getResourceCount(PlayerColor.WHITE, type));
        }
        assertEquals(bankBefore, bankCounts());
        assertFalse(game.hasRolledThisTurn());
        roll(2);
        game.endTurn();
        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
    }

    @Then("WHITE has three total points and two public points")
    public void checkHiddenPoints() {
        assertEquals(3, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(2, game.getPublicVictoryPointCount(PlayerColor.WHITE));
        assertEquals(0, game.getPlayableDevCardCount(DevCardType.VICTORY_POINT));
    }

    private void turn(int total) {
        roll(total);
        game.endTurn();
    }

    private void roll(int total) {
        long seed = 0;
        while (new Dice(new Random(seed)).roll().getTotal() != total) {
            seed++;
        }
        diceRandom.setSeed(seed);
        assertEquals(total, game.rollDice().getTotal());
    }

    private int total(PlayerColor color) {
        int count = 0;
        for (ResourceCardType type : ResourceCardType.values()) {
            count += game.getResourceCount(color, type);
        }
        return count;
    }

    private Map<ResourceCardType, Integer> bankCounts() {
        Map<ResourceCardType, Integer> counts = new EnumMap<>(ResourceCardType.class);
        for (ResourceCardType type : ResourceCardType.values()) {
            counts.put(type, game.getBankResourceCount(type));
        }
        return counts;
    }
}
