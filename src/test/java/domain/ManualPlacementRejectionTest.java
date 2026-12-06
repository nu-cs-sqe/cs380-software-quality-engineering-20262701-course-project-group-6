package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ManualPlacementRejectionTest {
    @Test
    void PickColor_NullBeforeStartingRoll_PreservesState() {
        GameSession game = new GameSession(3, SetupMode.MANUAL, new Random(7));

        reject(game, IllegalArgumentException.class, () -> game.pickColor(null));
    }

    @Test
    void PickColor_NullDuringColorPicking_PreservesState() {
        GameSession game = new GameSession(3, SetupMode.MANUAL, new Random(7));
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.WHITE);

        reject(game, IllegalArgumentException.class, () -> game.pickColor(null));
    }

    @Test
    void PickColor_NullAfterAllColorsChosen_PreservesState() {
        GameSession game = startedGame();

        reject(game, IllegalArgumentException.class, () -> game.pickColor(null));
    }

    @Test
    void PlaceSetupSettlement_NullPlayer_PreservesState() {
        GameSession game = startedGame();

        reject(game, IllegalArgumentException.class, () -> game.placeSetupSettlement(null, 0));
    }

    @Test
    void PlaceSetupSettlement_OtherPlayer_PreservesState() {
        GameSession game = startedGame();

        reject(game, IllegalStateException.class, () -> game.placeSetupSettlement(PlayerColor.BLUE, 0));
    }

    @Test
    void PlaceSetupSettlement_UnpickedPlayer_PreservesState() {
        GameSession game = startedGame();

        reject(game, IllegalStateException.class, () -> game.placeSetupSettlement(PlayerColor.RED, 0));
    }

    @Test
    void PlaceSetupSettlement_ColorsNotChosen_PreservesState() {
        GameSession game = new GameSession(3, SetupMode.MANUAL, new Random(7));

        reject(game, IllegalStateException.class, () -> game.placeSetupSettlement(PlayerColor.WHITE, 0));
    }

    @Test
    void PlaceSetupSettlement_RoadStillPending_PreservesState() {
        GameSession game = startedGame();
        game.placeSetupSettlement(PlayerColor.WHITE, 0);

        reject(game, IllegalStateException.class, () -> game.placeSetupSettlement(PlayerColor.WHITE, 2));
    }

    @Test
    void PlaceSetupSettlement_CompletedManualSetup_PreservesState() {
        GameSession game = completedGame();

        reject(game, IllegalStateException.class, () -> game.placeSetupSettlement(PlayerColor.WHITE, 53));
    }

    @Test
    void PlaceSetupSettlement_BeginnerMode_PreservesState() {
        GameSession game = beginnerGame();

        reject(game, IllegalStateException.class, () -> game.placeSetupSettlement(PlayerColor.WHITE, 53));
    }

    @Test
    void PlaceSetupRoad_CompletedManualSetup_PreservesState() {
        GameSession game = completedGame();

        reject(game, IllegalStateException.class, () -> game.placeSetupRoad(PlayerColor.WHITE, 71));
    }

    @Test
    void PlaceSetupRoad_BeginnerMode_PreservesState() {
        GameSession game = beginnerGame();

        reject(game, IllegalStateException.class, () -> game.placeSetupRoad(PlayerColor.WHITE, 71));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 54})
    void PlaceSetupSettlement_InvalidNodeId_AllowsRetry(int nodeId) {
        assertSettlementRetry(nodeId);
    }

    @Test
    void PlaceSetupSettlement_OccupiedNode_AllowsRetry() {
        assertSettlementRetry(0);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 8})
    void PlaceSetupSettlement_AdjacentNode_AllowsRetry(int nodeId) {
        assertSettlementRetry(nodeId);
    }

    @Test
    void PlaceSetupRoad_NoPendingSettlement_PreservesState() {
        GameSession game = startedGame();

        reject(game, IllegalStateException.class, () -> game.placeSetupRoad(PlayerColor.WHITE, 0));
    }

    @Test
    void PlaceSetupRoad_NullPlayer_PreservesState() {
        GameSession game = startedGame();
        game.placeSetupSettlement(PlayerColor.WHITE, 0);

        reject(game, IllegalArgumentException.class, () -> game.placeSetupRoad(null, 0));
    }

    @Test
    void PlaceSetupRoad_OtherPlayer_PreservesState() {
        GameSession game = startedGame();
        game.placeSetupSettlement(PlayerColor.WHITE, 0);

        reject(game, IllegalStateException.class, () -> game.placeSetupRoad(PlayerColor.BLUE, 0));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 72})
    void PlaceSetupRoad_InvalidEdgeId_PreservesPayoutAndAllowsRetry(int edgeId) {
        assertRoadRetry(edgeId);
    }

    @Test
    void PlaceSetupRoad_OccupiedEdge_PreservesPayoutAndAllowsRetry() {
        assertRoadRetry(0);
    }

    @Test
    void PlaceSetupRoad_DisconnectedEdge_PreservesPayoutAndAllowsRetry() {
        assertRoadRetry(71);
    }

    @Test
    void PlaceSetupRoad_TouchesEarlierOwnSettlement_RejectsWithoutLosingPendingPlacement() {
        GameSession game = startedGame();
        for (int pair = 0; pair < 3; pair++) {
            placePair(game);
        }
        game.placeSetupSettlement(PlayerColor.ORANGE, 29);
        int oldSettlementEdge = game.getBoard().getSetupRoadSpots(4).iterator().next();
        assertFalse(game.getSetupRoadSpots().contains(oldSettlementEdge));

        reject(game, IllegalStateException.class, () -> game.placeSetupRoad(PlayerColor.ORANGE, oldSettlementEdge));

        game.placeSetupRoad(PlayerColor.ORANGE, game.getSetupRoadSpots().iterator().next());
        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
    }

    private static void reject(GameSession game, Class<? extends RuntimeException> type, Runnable action) {
        List<Object> before = snapshot(game);

        RuntimeException error = assertThrows(type, action::run);

        assertFalse(error.getMessage().isBlank());
        assertEquals(before, snapshot(game));
    }

    private static List<Object> snapshot(GameSession game) {
        List<Object> state = new ArrayList<>();
        state.add(game.getSetupStep());
        state.add(game.getSetupRound());
        state.add(game.getSetupSettlementSpots());
        state.add(game.getSetupRoadSpots());
        state.add(game.getBoard().getStartingResourceNodes());
        state.add(game.getBoard().getNodes().stream().map(Node::getBuildingColor).collect(Collectors.toList()));
        state.add(game.getBoard().getEdges().stream().map(Edge::getRoadColor).collect(Collectors.toList()));
        if (game.getSetupStep() != SetupStep.COLORS) {
            state.add(game.getCurrentColor());
        }
        for (PlayerColor color : game.getTurnOrder()) {
            state.add(List.of(game.getSettlementsRemaining(color), game.getRoadsRemaining(color),
                    game.getVictoryPointCount(color)));
            for (ResourceCardType resource : ResourceCardType.values()) {
                state.add(game.getResourceCount(color, resource));
            }
        }
        for (ResourceCardType resource : ResourceCardType.values()) {
            state.add(game.getBankResourceCount(resource));
        }
        state.add(game.getDevelopmentCardsRemaining());
        return state;
    }

    private static GameSession startedGame() {
        GameSession game = new GameSession(3, SetupMode.MANUAL, new Random(7));
        pickColors(game);
        return game;
    }

    private static void pickColors(GameSession game) {
        game.rollForStartingOrder();
        for (PlayerColor color : List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE)) {
            game.pickColor(color);
        }
    }

    private static void placePair(GameSession game) {
        PlayerColor color = game.getCurrentColor();
        game.placeSetupSettlement(color, game.getSetupSettlementSpots().iterator().next());
        game.placeSetupRoad(color, game.getSetupRoadSpots().iterator().next());
    }

    private static GameSession completedGame() {
        GameSession game = startedGame();
        while (game.getSetupStep() != SetupStep.COMPLETE) {
            placePair(game);
        }
        return game;
    }

    private static GameSession beginnerGame() {
        GameSession game = new GameSession(3, new Random(7));
        pickColors(game);
        return game;
    }

    private static void assertSettlementRetry(int nodeId) {
        GameSession game = startedGame();
        placePair(game);

        reject(game, IllegalStateException.class, () -> game.placeSetupSettlement(PlayerColor.BLUE, nodeId));

        game.placeSetupSettlement(PlayerColor.BLUE, 2);
        assertEquals(SetupStep.ROAD, game.getSetupStep());
        assertEquals(1, game.getVictoryPointCount(PlayerColor.BLUE));
    }

    private static void assertRoadRetry(int edgeId) {
        GameSession game = startedGame();
        for (int pair = 0; pair < 3; pair++) {
            placePair(game);
        }
        game.placeSetupSettlement(PlayerColor.ORANGE, 29);
        assertEquals(2, game.getResourceCount(PlayerColor.ORANGE, ResourceCardType.LUMBER));

        reject(game, IllegalStateException.class, () -> game.placeSetupRoad(PlayerColor.ORANGE, edgeId));

        game.placeSetupRoad(PlayerColor.ORANGE, game.getSetupRoadSpots().iterator().next());
        assertEquals(2, game.getResourceCount(PlayerColor.ORANGE, ResourceCardType.LUMBER));
        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
    }
}
