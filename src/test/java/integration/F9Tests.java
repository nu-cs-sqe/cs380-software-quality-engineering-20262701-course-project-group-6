package integration;

import domain.GameBoard;
import domain.GameSession;
import domain.HarborType;
import domain.Player;
import domain.PlayerColor;
import domain.ResourceCardType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class F9Tests {
    private static final long GAME_SEED = 0L;
    private static final int SAFE_ROLL_DIE_ONE = 1;
    private static final int SAFE_ROLL_DIE_TWO = 1;
    private static final int THREE_PLAYERS = 3;
    private static final int GENERIC_HARBOR_NODE = 0;
    private static final int LUMBER_HARBOR_NODE = 17;
    private static final List<Integer> GENERIC_HARBOR_ROADS = List.of(19, 11, 6);
    private static final List<Integer> LUMBER_HARBOR_ROADS = List.of(24);

    private GameSession game;
    private List<Object> snapshotBefore;
    private RuntimeException tradeError;

    @Given("an F9 three-player game on WHITE's rolled turn with {int} {word} and no harbors")
    public void gameOnRolledTurnWithResource(int count, String resourceName) {
        ResourceCardType type = ResourceCardType.valueOf(resourceName);
        game = new GameSession(THREE_PLAYERS, new Random(GAME_SEED),
                SeededDice.rolling(SAFE_ROLL_DIE_ONE, SAFE_ROLL_DIE_TWO));
        game.rollForStartingOrder();
        for (PlayerColor color : List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE)) {
            game.pickColor(color);
        }
        game.rollDice();
        Player white = playerByColor(PlayerColor.WHITE);
        setPlayerResourceCount(white, type, count);
    }

    @When("WHITE builds roads and a settlement on F9 harbor node {int}")
    public void whitePlacesSettlementOnHarborNode(int nodeId) {
        GameBoard board = game.getBoard();
        List<Integer> roadsToBuild = roadsForHarborNode(nodeId);
        for (int edgeId : roadsToBuild) {
            board.buildRoad(edgeId, PlayerColor.WHITE);
        }
        board.buildSettlement(nodeId, PlayerColor.WHITE);
    }

    @When("WHITE executes an F9 trade of {string} for {string} via {word} harbor")
    public void whiteTrades(String giveSpec, String receiveSpec, String harborName) {
        String[] giveParts = giveSpec.trim().split("\\s+");
        String[] receiveParts = receiveSpec.trim().split("\\s+");
        int giveCount = Integer.parseInt(giveParts[0]);
        int receiveCount = Integer.parseInt(receiveParts[0]);
        assertEquals(1, receiveCount);
        ResourceCardType give = ResourceCardType.valueOf(giveParts[1]);
        ResourceCardType receive = ResourceCardType.valueOf(receiveParts[1]);
        HarborType harbor = HarborType.valueOf(harborName);
        assertEquals(giveCount, game.getResourceCount(PlayerColor.WHITE, give));
        game.trade(harbor, give, receive);
    }

    @When("WHITE attempts an F9 trade of {string} for {string} via {word} harbor")
    public void whiteAttemptsInvalidTrade(String giveSpec, String receiveSpec, String harborName) {
        String[] giveParts = giveSpec.trim().split("\\s+");
        String[] receiveParts = receiveSpec.trim().split("\\s+");
        int giveCount = Integer.parseInt(giveParts[0]);
        int receiveCount = Integer.parseInt(receiveParts[0]);
        assertEquals(1, receiveCount);
        ResourceCardType give = ResourceCardType.valueOf(giveParts[1]);
        ResourceCardType receive = ResourceCardType.valueOf(receiveParts[1]);
        HarborType harbor = HarborType.valueOf(harborName);
        assertEquals(giveCount, game.getResourceCount(PlayerColor.WHITE, give));
        snapshotBefore = captureState();
        tradeError = null;
        try {
            game.trade(harbor, give, receive);
        } catch (IllegalArgumentException | IllegalStateException error) {
            tradeError = error;
        }
    }

    @Then("after the F9 trade WHITE holds {int} {word} and {int} {word}")
    public void whiteHoldsResources(int firstCount, String firstName, int secondCount, String secondName) {
        assertEquals(firstCount, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.valueOf(firstName)));
        assertEquals(secondCount, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.valueOf(secondName)));
    }

    @Then("after the F9 trade the bank has {int} {word} and {int} {word}")
    public void bankHasResources(int firstCount, String firstName, int secondCount, String secondName) {
        assertEquals(firstCount, game.getBankResourceCount(ResourceCardType.valueOf(firstName)));
        assertEquals(secondCount, game.getBankResourceCount(ResourceCardType.valueOf(secondName)));
    }

    @Then("the F9 trade is rejected without changing resources or bank counts")
    public void tradeRejectedWithoutChanges() {
        assertNotNull(tradeError);
        assertEquals(snapshotBefore, captureState());
    }

    private List<Integer> roadsForHarborNode(int nodeId) {
        if (nodeId == GENERIC_HARBOR_NODE) {
            return GENERIC_HARBOR_ROADS;
        }
        if (nodeId == LUMBER_HARBOR_NODE) {
            return LUMBER_HARBOR_ROADS;
        }
        throw new IllegalArgumentException("Unsupported harbor node in test: " + nodeId);
    }

    private void setPlayerResourceCount(Player player, ResourceCardType type, int targetCount) {
        int current = player.getResourceCount(type);
        if (current > targetCount) {
            int excess = current - targetCount;
            player.useResource(type, excess);
            invokeBank("depositResource", type, excess);
        } else if (current < targetCount) {
            int needed = targetCount - current;
            invokeBank("withdrawResource", type, needed);
            player.collectResource(type, needed);
        }
    }

    private void invokeBank(String methodName, ResourceCardType type, int amount) {
        try {
            Field bankField = GameSession.class.getDeclaredField("bank");
            bankField.setAccessible(true);
            Object bank = bankField.get(game);
            bank.getClass().getMethod(methodName, ResourceCardType.class, int.class).invoke(bank, type, amount);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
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

    private List<Object> captureState() {
        List<Object> state = new ArrayList<>();
        for (ResourceCardType type : ResourceCardType.values()) {
            state.add(game.getBankResourceCount(type));
            for (PlayerColor color : game.getTurnOrder()) {
                state.add(game.getResourceCount(color, type));
            }
        }
        return state;
    }
}