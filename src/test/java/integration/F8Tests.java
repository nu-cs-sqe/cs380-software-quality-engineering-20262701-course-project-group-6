package integration;

import domain.Edge;
import domain.GameSession;
import domain.Node;
import domain.PlayerColor;
import domain.ResourceCardType;
import domain.SetupMode;
import domain.SetupStep;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class F8Tests {
    private GameSession game;
    private int playerCount;
    private int completedPairs;
    private List<Object> beforeRejection;
    private IllegalStateException placementError;
    private List<Object> beforeEndTurn;

    @Given("a manual game for {int} players with colors chosen in roll order")
    public void aManualGameWithColorsChosen(int count) {
        playerCount = count;
        game = new GameSession(count, SetupMode.MANUAL, new Random(7), SeededDice.rolling(3, 3));
        List<Integer> seats = game.rollForStartingOrder();
        List<PlayerColor> colors = List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE, PlayerColor.RED);
        for (int index = 0; index < count; index++) {
            assertEquals(seats.get(index), game.getSeatToPick());
            game.pickColor(colors.get(index));
        }
    }

    @Then("manual setup starts with empty positions and full supplies")
    public void manualSetupStartsEmpty() {
        assertTrue(game.getBoard().getNodes().stream().noneMatch(Node::isOccupied));
        assertTrue(game.getBoard().getEdges().stream().noneMatch(Edge::isOccupied));
        assertTrue(game.getBoard().getStartingResourceNodes().isEmpty());
        for (PlayerColor color : game.getTurnOrder()) {
            assertEquals(5, game.getSettlementsRemaining(color));
            assertEquals(4, game.getCitiesRemaining(color));
            assertEquals(15, game.getRoadsRemaining(color));
            assertEquals(0, game.getVictoryPointCount(color));
            for (ResourceCardType type : ResourceCardType.values()) {
                assertEquals(0, game.getResourceCount(color, type));
                assertEquals(19, game.getBankResourceCount(type));
            }
        }
        assertEquals(25, game.getDevelopmentCardsRemaining());
    }

    @When("the players place these manual starting pairs:")
    public void thePlayersPlaceStartingPairs(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            PlayerColor color = PlayerColor.valueOf(row.get("color"));
            assertEquals(color, game.getCurrentColor());
            assertEquals(completedPairs < playerCount ? 1 : 2, game.getSetupRound());
            assertEquals(SetupStep.SETTLEMENT, game.getSetupStep());
            game.placeSetupSettlement(color, Integer.parseInt(row.get("settlement")));
            assertEquals(color, game.getCurrentColor());
            assertEquals(SetupStep.ROAD, game.getSetupStep());
            game.placeSetupRoad(color, Integer.parseInt(row.get("road")));
            completedPairs++;
        }
    }

    @Then("manual setup is complete with two pairs per player and WHITE ready to roll")
    public void manualSetupIsComplete() {
        assertEquals(SetupStep.COMPLETE, game.getSetupStep());
        assertEquals(0, game.getSetupRound());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertFalse(game.hasRolledThisTurn());
        assertTrue(game.getSetupSettlementSpots().isEmpty());
        assertTrue(game.getSetupRoadSpots().isEmpty());
        assertEquals(playerCount * 2, game.getBoard().getNodes().stream().filter(Node::isOccupied).count());
        assertEquals(playerCount * 2, game.getBoard().getEdges().stream().filter(Edge::isOccupied).count());
        for (PlayerColor color : game.getTurnOrder()) {
            assertEquals(3, game.getSettlementsRemaining(color));
            assertEquals(4, game.getCitiesRemaining(color));
            assertEquals(13, game.getRoadsRemaining(color));
            assertEquals(2, game.getVictoryPointCount(color));
        }
        assertEquals(25, game.getDevelopmentCardsRemaining());
    }

    @Then("manual players received these starting resources:")
    public void manualPlayersReceivedResources(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            PlayerColor color = PlayerColor.valueOf(row.get("color"));
            for (ResourceCardType type : ResourceCardType.values()) {
                assertEquals(Integer.parseInt(row.get(type.name())), game.getResourceCount(color, type),
                        color + " " + type);
            }
        }
    }

    @Then("manual resource totals agree with the bank")
    public void manualResourcesAgreeWithBank() {
        for (ResourceCardType type : ResourceCardType.values()) {
            int held = game.getTurnOrder().stream().mapToInt(color -> game.getResourceCount(color, type)).sum();
            assertEquals(19, held + game.getBankResourceCount(type), type.name());
        }
    }

    @When("WHITE rolls a 6 after manual setup and builds road {int}")
    public void whiteRollsAndBuilds(int edgeId) {
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(6, game.rollDice().getTotal());
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        game.buildRoad(edgeId);
        assertEquals(12, game.getRoadsRemaining(PlayerColor.WHITE));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        beforeEndTurn = resourceState();
        game.endTurn();
    }

    @Then("normal play advances to BLUE without another setup payout")
    public void normalPlayAdvances() {
        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
        assertEquals(SetupStep.COMPLETE, game.getSetupStep());
        assertFalse(game.hasRolledThisTurn());
        assertEquals(beforeEndTurn, resourceState());
        manualResourcesAgreeWithBank();
    }

    @When("{word} places manual settlement {int}")
    public void playerPlacesSettlement(String color, int nodeId) {
        game.placeSetupSettlement(PlayerColor.valueOf(color), nodeId);
    }

    @When("{word} places manual road {int}")
    public void playerPlacesRoad(String color, int edgeId) {
        game.placeSetupRoad(PlayerColor.valueOf(color), edgeId);
    }

    @When("{word} tries manual settlement {int}")
    public void playerTriesSettlement(String color, int nodeId) {
        attempt(() -> game.placeSetupSettlement(PlayerColor.valueOf(color), nodeId));
    }

    @When("{word} tries manual road {int}")
    public void playerTriesRoad(String color, int edgeId) {
        attempt(() -> game.placeSetupRoad(PlayerColor.valueOf(color), edgeId));
    }

    @Then("the manual placement is rejected without changing setup state or resources")
    public void placementIsRejectedWithoutChanges() {
        assertNotNull(placementError);
        assertEquals(beforeRejection, setupState());
    }

    @Then("{word} is the manual setup player in round {int}")
    public void playerIsActive(String color, int round) {
        assertEquals(PlayerColor.valueOf(color), game.getCurrentColor());
        assertEquals(round, game.getSetupRound());
        assertEquals(SetupStep.SETTLEMENT, game.getSetupStep());
    }

    @Then("ORANGE still holds 2 lumber and 1 grain from the second settlement")
    public void orangeKeepsPayout() {
        assertEquals(2, game.getResourceCount(PlayerColor.ORANGE, ResourceCardType.LUMBER));
        assertEquals(1, game.getResourceCount(PlayerColor.ORANGE, ResourceCardType.GRAIN));
    }

    private void attempt(Runnable action) {
        beforeRejection = setupState();
        placementError = null;
        try {
            action.run();
        } catch (IllegalStateException rejected) {
            placementError = rejected;
        }
    }

    private List<Object> setupState() {
        List<Object> state = resourceState();
        state.add(game.getSetupStep());
        state.add(game.getSetupRound());
        state.add(game.getCurrentColor());
        state.add(game.getSetupRoadSpots());
        state.add(game.getSetupSettlementSpots());
        state.add(game.getBoard().getStartingResourceNodes());
        state.add(game.getBoard().getNodes().stream().map(Node::getBuildingColor).collect(Collectors.toList()));
        state.add(game.getBoard().getEdges().stream().map(Edge::getRoadColor).collect(Collectors.toList()));
        for (PlayerColor color : game.getTurnOrder()) {
            state.add(List.of(game.getSettlementsRemaining(color), game.getRoadsRemaining(color),
                    game.getVictoryPointCount(color)));
        }
        return state;
    }

    private List<Object> resourceState() {
        List<Object> state = new ArrayList<>();
        for (ResourceCardType type : ResourceCardType.values()) {
            state.add(game.getBankResourceCount(type));
            for (PlayerColor color : game.getTurnOrder()) {
                state.add(game.getResourceCount(color, type));
            }
        }
        state.add(game.getDevelopmentCardsRemaining());
        return state;
    }
}
