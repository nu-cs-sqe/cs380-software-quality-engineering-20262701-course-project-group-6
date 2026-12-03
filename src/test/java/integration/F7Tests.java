package integration;

import domain.DevCardType;
import domain.Dice;
import domain.GameSession;
import domain.Player;
import domain.PlayerColor;
import domain.ResourceCardType;
import domain.RobberStep;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class F7Tests {
    private static final int SAFE_ROLL = 12;
    private final Random diceRandom = new Random(0);
    private GameSession game;

    @Given("a started three-player game on WHITE's turn")
    public void startedGameOnWhiteTurn() {
        game = new GameSession(3, new Random(0), new Dice(diceRandom));
        game.rollForStartingOrder();
        for (PlayerColor color : List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE)) {
            game.pickColor(color);
        }
        roll(SAFE_ROLL);
    }

    @When("WHITE has a continuous road of 4 segments and builds a 5th connected segment")
    public void whiteHasFourRoadSegments() {
        game.getBoard().buildRoad(24, PlayerColor.WHITE);
        game.getBoard().buildRoad(18, PlayerColor.WHITE);
        giveResourcesAndBuildRoad(10);
    }

    @When("WHITE builds a 5th connected segment")
    public void whiteBuildsFifthRoadSegment() {
        giveResourcesAndBuildRoad(6);
    }

    @When("BLUE builds a continuous road of 5 segments on BLUE's turn")
    public void blueBuildsFiveRoadSegments() {
        game.endTurn();
        roll(SAFE_ROLL);
        game.getBoard().buildRoad(63, PlayerColor.BLUE);
        game.getBoard().buildRoad(68, PlayerColor.BLUE);
        game.getBoard().buildRoad(69, PlayerColor.BLUE);
        giveResourcesAndBuildRoad(70);
    }

    @When("BLUE builds a 6th connected segment on BLUE's turn")
    public void blueBuildsSixthRoadSegment() {
        giveResourcesAndBuildRoad(71);
    }

    @Then("the Longest Road holder is NONE and WHITE has {int} victory points")
    public void checkLongestRoadNoneAndPoints(int points) {
        assertEquals(Optional.empty(), game.getLongestRoadHolder());
        assertEquals(points, game.getVictoryPointCount(PlayerColor.WHITE));
    }

    @Then("the Longest Road holder is WHITE and WHITE has {int} victory points")
    public void checkLongestRoadWhiteAndPoints(int points) {
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLongestRoadHolder());
        assertEquals(points, game.getVictoryPointCount(PlayerColor.WHITE));
    }

    @Then("the Longest Road holder is WHITE and BLUE has {int} victory points")
    public void checkLongestRoadWhiteAndBluePoints(int bluePoints) {
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLongestRoadHolder());
        assertEquals(bluePoints, game.getVictoryPointCount(PlayerColor.BLUE));
    }

    @Then("the Longest Road holder is BLUE and BLUE has {int} victory points and WHITE has {int} victory points")
    public void checkLongestRoadBlueAndBothPoints(int bluePoints, int whitePoints) {
        assertEquals(Optional.of(PlayerColor.BLUE), game.getLongestRoadHolder());
        assertEquals(bluePoints, game.getVictoryPointCount(PlayerColor.BLUE));
        assertEquals(whitePoints, game.getVictoryPointCount(PlayerColor.WHITE));
    }

    @Given("WHITE holds Longest Road with a 4-segment road on WHITE's turn")
    public void whiteHoldsLongestRoad() {
        startedGameOnWhiteTurn();
        game.getBoard().buildRoad(30, PlayerColor.WHITE);
        game.getBoard().buildRoad(29, PlayerColor.WHITE);
        game.getBoard().buildRoad(36, PlayerColor.WHITE);
        giveResourcesAndBuildRoad(44);
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLongestRoadHolder());
    }

    @When("BLUE builds a settlement on node 33 splitting WHITE's road")
    public void blueSplitsRoad() {
        game.endTurn();
        roll(SAFE_ROLL);
        game.getBoard().buildRoad(45, PlayerColor.BLUE);
        giveResourcesAndBuildSettlement(33);
    }

    @Then("the Longest Road holder is {word}")
    public void checkLongestRoadHolder(String holder) {
        Optional<PlayerColor> expected = "NONE".equals(holder)
                ? Optional.empty()
                : Optional.of(PlayerColor.valueOf(holder));
        assertEquals(expected, game.getLongestRoadHolder());
    }

    @When("WHITE plays 2 Knights")
    public void whitePlaysTwoKnights() {
        Player white = playerByColor(PlayerColor.WHITE);
        white.collectDevCard(DevCardType.KNIGHT);
        white.collectDevCard(DevCardType.KNIGHT);
        advanceFullRound(SAFE_ROLL);
        playKnightAndClearRobber();
        advanceFullRound(SAFE_ROLL);
        playKnightAndClearRobber();
    }

    @Then("the Largest Army holder is NONE and WHITE has {int} victory points")
    public void checkLargestArmyNoneAndWhitePoints(int points) {
        assertEquals(Optional.empty(), game.getLargestArmyHolder());
        assertEquals(points, game.getVictoryPointCount(PlayerColor.WHITE));
    }

    @When("WHITE plays a 3rd Knight")
    public void whitePlaysThirdKnight() {
        Player white = playerByColor(PlayerColor.WHITE);
        white.collectDevCard(DevCardType.KNIGHT);
        advanceFullRound(SAFE_ROLL);
        playKnightAndClearRobber();
    }

    @Then("the Largest Army holder is WHITE and WHITE has {int} victory points")
    public void checkLargestArmyWhiteAndWhitePoints(int points) {
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLargestArmyHolder());
        assertEquals(points, game.getVictoryPointCount(PlayerColor.WHITE));
    }

    @When("BLUE plays 3 Knights on BLUE's turn")
    public void bluePlaysThreeKnights() {
        game.endTurn();
        roll(SAFE_ROLL);
        Player blue = playerByColor(PlayerColor.BLUE);
        blue.collectDevCard(DevCardType.KNIGHT);
        blue.collectDevCard(DevCardType.KNIGHT);
        blue.collectDevCard(DevCardType.KNIGHT);
        advanceFullRound(SAFE_ROLL);
        playKnightAndClearRobber();
        advanceFullRound(SAFE_ROLL);
        playKnightAndClearRobber();
        advanceFullRound(SAFE_ROLL);
        playKnightAndClearRobber();
    }

    @Then("the Largest Army holder is {word}")
    public void checkLargestArmyHolder(String holder) {
        Optional<PlayerColor> expected = "NONE".equals(holder)
                ? Optional.empty()
                : Optional.of(PlayerColor.valueOf(holder));
        assertEquals(expected, game.getLargestArmyHolder());
    }

    @When("BLUE plays a 4th Knight on BLUE's turn")
    public void bluePlaysFourthKnight() {
        Player blue = playerByColor(PlayerColor.BLUE);
        blue.collectDevCard(DevCardType.KNIGHT);
        advanceFullRound(SAFE_ROLL);
        playKnightAndClearRobber();
    }

    @Then("the Largest Army holder is BLUE and BLUE has {int} victory points and WHITE has {int} victory points")
    public void checkLargestArmyBlueAndBothPoints(int bluePoints, int whitePoints) {
        assertEquals(Optional.of(PlayerColor.BLUE), game.getLargestArmyHolder());
        assertEquals(bluePoints, game.getVictoryPointCount(PlayerColor.BLUE));
        assertEquals(whitePoints, game.getVictoryPointCount(PlayerColor.WHITE));
    }

    @Given("WHITE has 9 victory points on WHITE's turn")
    public void whiteHasNinePoints() {
        startedGameOnWhiteTurn();
        Player white = playerByColor(PlayerColor.WHITE);
        for (int i = 0; i < 7; i++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        assertEquals(9, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.empty(), game.getWinner());
    }

    @When("WHITE upgrades a settlement to a city at node 19")
    public void whiteUpgradesToCityAtNode19() {
        Player white = playerByColor(PlayerColor.WHITE);
        ensureResourceFromBank(white, ResourceCardType.ORE, 3);
        ensureResourceFromBank(white, ResourceCardType.GRAIN, 2);
        game.buildCity(19);
    }

    @Then("WHITE has {int} total points and {int} public points")
    public void checkTotalAndPublicPoints(int total, int publicPoints) {
        assertEquals(total, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(publicPoints, game.getPublicVictoryPointCount(PlayerColor.WHITE));
    }

    @Then("the winner is {word}")
    public void checkWinner(String expectedWinner) {
        Optional<PlayerColor> expected = "NONE".equals(expectedWinner)
                ? Optional.empty()
                : Optional.of(PlayerColor.valueOf(expectedWinner));
        assertEquals(expected, game.getWinner());
    }

    @Then("further actions by WHITE are rejected")
    public void furtherActionsRejected() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, game::endTurn);
        assertTrue(ex.getMessage().contains("Game is over; WHITE has already won"));
        assertThrows(IllegalStateException.class, game::rollDice);
        assertThrows(IllegalStateException.class, () -> game.buildRoad(24));
        assertThrows(IllegalStateException.class, () -> game.buildSettlement(18));
        assertThrows(IllegalStateException.class, () -> game.buildCity(19));
    }

    @Given("BLUE has 10 victory points during WHITE's turn")
    public void blueHasTenPointsDuringWhiteTurn() {
        startedGameOnWhiteTurn();
        Player blue = playerByColor(PlayerColor.BLUE);
        for (int i = 0; i < 8; i++) {
            blue.collectDevCard(DevCardType.VICTORY_POINT);
        }
        assertEquals(10, game.getVictoryPointCount(PlayerColor.BLUE));
    }

    @When("WHITE ends the turn to BLUE")
    public void whiteEndsTurnToBlue() {
        game.endTurn();
    }

    @Then("the current player is {word}")
    public void checkCurrentPlayer(String color) {
        assertEquals(PlayerColor.valueOf(color), game.getCurrentColor());
    }

    private void roll(int total) {
        long seed = 0;
        while (new Dice(new Random(seed)).roll().getTotal() != total) {
            seed++;
        }
        diceRandom.setSeed(seed);
        assertEquals(total, game.rollDice().getTotal());
    }

    private void advanceFullRound(int rollTotal) {
        int steps = game.getTurnOrder().size();
        for (int i = 0; i < steps; i++) {
            game.endTurn();
            roll(rollTotal);
        }
    }

    private int nextRobberTileId() {
        int currentTile = game.getBoard().getRobberTileId();
        return currentTile == 0 ? 1 : 0;
    }

    private void playKnightAndClearRobber() {
        game.playKnight();
        game.moveRobber(nextRobberTileId());
        if (game.getRobberStep() == RobberStep.STEAL && !game.getStealTargets().isEmpty()) {
            game.steal(game.getStealTargets().iterator().next());
        }
        assertEquals(RobberStep.NONE, game.getRobberStep());
    }

    private void ensureResourceFromBank(Player player, ResourceCardType type, int desired) {
        int current = player.getResourceCount(type);
        if (current < desired) {
            int needed = desired - current;
            int availableInBank = game.getBankResourceCount(type);
            int toTake = Math.min(needed, availableInBank);
            if (toTake > 0) {
                try {
                    Field bankField = GameSession.class.getDeclaredField("bank");
                    bankField.setAccessible(true);
                    Object bank = bankField.get(game);
                    bank.getClass().getMethod("withdrawResource", ResourceCardType.class, int.class)
                            .invoke(bank, type, toTake);
                    player.collectResource(type, toTake);
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError(e);
                }
            }
        }
    }

    private void giveResourcesAndBuildRoad(int edgeId) {
        Player current = playerByColor(game.getCurrentColor());
        ensureResourceFromBank(current, ResourceCardType.BRICK, 1);
        ensureResourceFromBank(current, ResourceCardType.LUMBER, 1);
        game.buildRoad(edgeId);
    }

    private void giveResourcesAndBuildSettlement(int nodeId) {
        Player current = playerByColor(game.getCurrentColor());
        ensureResourceFromBank(current, ResourceCardType.BRICK, 1);
        ensureResourceFromBank(current, ResourceCardType.LUMBER, 1);
        ensureResourceFromBank(current, ResourceCardType.WOOL, 1);
        ensureResourceFromBank(current, ResourceCardType.GRAIN, 1);
        game.buildSettlement(nodeId);
    }

    private Player playerByColor(PlayerColor color) {
        try {
            Field field = GameSession.class.getDeclaredField("players");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<PlayerColor, Player> map = (Map<PlayerColor, Player>) field.get(game);
            return map.get(color);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}