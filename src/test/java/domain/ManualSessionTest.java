package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManualSessionTest {
    private static final List<PlayerColor> COLORS = List.of(
            PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE, PlayerColor.RED);

    @ParameterizedTest
    @ValueSource(ints = {3, 4})
    void Constructor_ManualMode_StartsWithEmptyBoardAndFullBank(int count) {
        GameSession game = new GameSession(count, SetupMode.MANUAL, new Random(7));

        assertEquals(SetupMode.MANUAL, game.getSetupMode());
        assertTrue(game.getBoard().getNodes().stream().noneMatch(Node::isOccupied));
        assertTrue(game.getBoard().getEdges().stream().noneMatch(Edge::isOccupied));
        assertEquals(25, game.getDevelopmentCardsRemaining());
        for (ResourceCardType type : ResourceCardType.values()) {
            assertEquals(19, game.getBankResourceCount(type));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 5})
    void Constructor_ManualModeInvalidPlayerCount_ThrowsIllegalArgumentException(int count) {
        assertThrows(IllegalArgumentException.class,
                () -> new GameSession(count, SetupMode.MANUAL, new Random(7)));
    }

    @Test
    void Constructor_NullMode_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new GameSession(3, null, new Random(7)));
    }

    @Test
    void Constructor_ManualModeNullRandom_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new GameSession(3, SetupMode.MANUAL, null));
    }

    @Test
    void Constructor_ManualModeNullDice_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new GameSession(3, new Random(7), null, SetupMode.MANUAL));
    }

    @Test
    void Constructor_ExplicitAndLegacyBeginnerModes_KeepOriginalPlacements() {
        GameSession explicit = new GameSession(3, SetupMode.BEGINNER, new Random(7));
        GameSession legacy = new GameSession(3, new Random(7));

        assertEquals(SetupMode.BEGINNER, legacy.getSetupMode());
        assertEquals(SetupMode.BEGINNER, explicit.getSetupMode());
        assertEquals(6, explicit.getBoard().getNodes().stream().filter(Node::isOccupied).count());
        assertEquals(legacy.getBoard().getStartingResourceNodes(), explicit.getBoard().getStartingResourceNodes());
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4})
    void PickColor_ManualMode_DoesNotPlacePiecesOrPayResources(int count) {
        GameSession game = pickedGame(count);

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
        assertTrue(game.getBoard().getStartingResourceNodes().isEmpty());
        assertTrue(game.getBoard().getNodes().stream().noneMatch(Node::isOccupied));
        assertEquals(25, game.getDevelopmentCardsRemaining());
    }

    @Test
    void PickColor_ThreePlayers_ExcludesRedWithoutChangingPicks() {
        GameSession game = new GameSession(3, SetupMode.MANUAL, new Random(7));
        assertEquals(3, game.getAvailableColors().size());
        game.rollForStartingOrder();

        assertThrows(IllegalStateException.class, () -> game.pickColor(PlayerColor.RED));

        assertTrue(game.getTurnOrder().isEmpty());
        assertEquals(3, game.getAvailableColors().size());
    }

    @Test
    void GetSetupStep_BeforeStartingRoll_OffersNoPlacements() {
        GameSession game = new GameSession(3, SetupMode.MANUAL, new Random(7));

        assertEquals(SetupStep.COLORS, game.getSetupStep());
        assertEquals(0, game.getSetupRound());
        assertTrue(game.getSetupSettlementSpots().isEmpty());
        assertTrue(game.getSetupRoadSpots().isEmpty());
        assertThrows(IllegalStateException.class, game::getCurrentColor);
    }

    @Test
    void GetSetupStep_OneColorStillMissing_OffersNoPlacements() {
        GameSession game = new GameSession(3, SetupMode.MANUAL, new Random(7));
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.WHITE);
        game.pickColor(PlayerColor.BLUE);

        assertEquals(SetupStep.COLORS, game.getSetupStep());
        assertEquals(0, game.getSetupRound());
        assertTrue(game.getSetupSettlementSpots().isEmpty());
        assertTrue(game.getSetupRoadSpots().isEmpty());
        assertThrows(IllegalStateException.class, game::getCurrentColor);
    }

    @Test
    void GetSetupStep_AllColorsChosen_OffersFirstSettlement() {
        GameSession game = pickedGame(3);

        assertEquals(SetupStep.SETTLEMENT, game.getSetupStep());
        assertEquals(1, game.getSetupRound());
        assertEquals(54, game.getSetupSettlementSpots().size());
        assertTrue(game.getSetupRoadSpots().isEmpty());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
    }

    @Test
    void PlaceSetupSettlement_FirstPlacement_UsesPieceThenWaitsForAttachedRoad() {
        GameSession game = pickedGame(3);

        game.placeSetupSettlement(PlayerColor.WHITE, 0);

        assertEquals(SetupStep.ROAD, game.getSetupStep());
        assertEquals(1, game.getSetupRound());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertEquals(Set.of(0, 6), game.getSetupRoadSpots());
        assertTrue(game.getSetupSettlementSpots().isEmpty());
        assertEquals(4, game.getSettlementsRemaining(PlayerColor.WHITE));
        assertEquals(15, game.getRoadsRemaining(PlayerColor.WHITE));
        assertEquals(1, game.getVictoryPointCount(PlayerColor.WHITE));
        for (ResourceCardType type : ResourceCardType.values()) {
            assertEquals(0, game.getResourceCount(PlayerColor.WHITE, type));
            assertEquals(19, game.getBankResourceCount(type));
        }
    }

    @Test
    void GetSetupStep_BeginnerColorsChosen_ReadyForNormalPlayWithoutPlacements() {
        GameSession game = new GameSession(3, new Random(7));
        game.rollForStartingOrder();
        for (PlayerColor color : COLORS.subList(0, 3)) {
            game.pickColor(color);
        }

        assertEquals(SetupStep.COMPLETE, game.getSetupStep());
        assertEquals(0, game.getSetupRound());
        assertTrue(game.getSetupSettlementSpots().isEmpty());
        assertTrue(game.getSetupRoadSpots().isEmpty());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertEquals(2, game.getVictoryPointCount(PlayerColor.WHITE));
        game.rollDice();
    }

    @Test
    void PlaceSetupRoad_ThreePlayers_FollowsForwardThenReverseOrder() {
        assertSnakeOrder(List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE,
                PlayerColor.ORANGE, PlayerColor.BLUE, PlayerColor.WHITE));
    }

    @Test
    void PlaceSetupRoad_FourPlayers_FollowsForwardThenReverseOrder() {
        assertSnakeOrder(List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE, PlayerColor.RED,
                PlayerColor.RED, PlayerColor.ORANGE, PlayerColor.BLUE, PlayerColor.WHITE));
    }

    @Test
    void PlaceSetupSettlement_SecondWithDuplicateResources_PaysImmediatelyAndOnlyOnce() {
        GameSession game = secondRoundGame();
        assertResourcePayout(game, Map.of());

        game.placeSetupSettlement(PlayerColor.ORANGE, 29);

        Map<ResourceCardType, Integer> expected = Map.of(ResourceCardType.LUMBER, 2, ResourceCardType.GRAIN, 1);
        assertResourcePayout(game, expected);
        assertEquals(Map.of(PlayerColor.ORANGE, 29), game.getBoard().getStartingResourceNodes());
        assertThrows(IllegalStateException.class, () -> game.placeSetupSettlement(PlayerColor.ORANGE, 29));
        assertResourcePayout(game, expected);
        game.placeSetupRoad(PlayerColor.ORANGE, game.getSetupRoadSpots().iterator().next());
        assertResourcePayout(game, expected);
    }

    @Test
    void PlaceSetupSettlement_SecondByDesert_PaysOnlyProducingTiles() {
        GameSession game = secondRoundGame();

        game.placeSetupSettlement(PlayerColor.ORANGE, 33);

        assertResourcePayout(game, Map.of(ResourceCardType.LUMBER, 1, ResourceCardType.GRAIN, 1));
    }

    @Test
    void PlaceSetupSettlement_SecondAtOuterCorner_PaysOneResource() {
        GameSession game = secondRoundGame();

        game.placeSetupSettlement(PlayerColor.ORANGE, 53);

        assertResourcePayout(game, Map.of(ResourceCardType.WOOL, 1));
    }

    @Test
    void GetVictoryPoints_ManualPlayersBeforePlacement_StartAtZeroWithoutAwards() {
        GameSession game = pickedGame(3);

        for (PlayerColor color : game.getTurnOrder()) {
            assertEquals(0, game.getPublicVictoryPointCount(color));
            assertEquals(0, game.getVictoryPointCount(color));
        }
        assertTrue(game.getLongestRoadHolder().isEmpty());
        assertTrue(game.getLargestArmyHolder().isEmpty());
        assertTrue(game.getWinner().isEmpty());
    }

    private static GameSession secondRoundGame() {
        GameSession game = pickedGame(3);
        for (int nodeId : List.of(0, 2, 4)) {
            placePair(game, nodeId);
        }
        return game;
    }

    private static void placePair(GameSession game, int nodeId) {
        PlayerColor color = game.getCurrentColor();
        game.placeSetupSettlement(color, nodeId);
        game.placeSetupRoad(color, game.getSetupRoadSpots().iterator().next());
    }

    private static void assertResourcePayout(GameSession game, Map<ResourceCardType, Integer> expected) {
        for (ResourceCardType type : ResourceCardType.values()) {
            int amount = expected.getOrDefault(type, 0);
            assertEquals(amount, game.getResourceCount(PlayerColor.ORANGE, type), type.name());
            assertEquals(19 - amount, game.getBankResourceCount(type), type.name());
        }
        assertEquals(25, game.getDevelopmentCardsRemaining());
    }

    private static void assertSnakeOrder(List<PlayerColor> expected) {
        int count = expected.size() / 2;
        GameSession game = pickedGame(count);
        for (int pair = 0; pair < expected.size(); pair++) {
            PlayerColor color = expected.get(pair);
            assertEquals(color, game.getCurrentColor());
            assertEquals(pair < count ? 1 : 2, game.getSetupRound());
            assertEquals(SetupStep.SETTLEMENT, game.getSetupStep());
            game.placeSetupSettlement(color, game.getSetupSettlementSpots().iterator().next());
            assertEquals(color, game.getCurrentColor());
            assertEquals(SetupStep.ROAD, game.getSetupStep());
            assertEquals(pair < count ? 1 : 2, game.getSetupRound());
            game.placeSetupRoad(color, game.getSetupRoadSpots().iterator().next());
        }
        assertEquals(SetupStep.COMPLETE, game.getSetupStep());
        assertEquals(0, game.getSetupRound());
        assertTrue(game.getSetupSettlementSpots().isEmpty());
        assertTrue(game.getSetupRoadSpots().isEmpty());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertFalse(game.hasRolledThisTurn());
        assertCompletedSupplies(game);
    }

    private static void assertCompletedSupplies(GameSession game) {
        for (PlayerColor color : game.getTurnOrder()) {
            assertEquals(3, game.getSettlementsRemaining(color));
            assertEquals(4, game.getCitiesRemaining(color));
            assertEquals(13, game.getRoadsRemaining(color));
            assertEquals(2, game.getVictoryPointCount(color));
        }
        assertEquals(25, game.getDevelopmentCardsRemaining());
    }

    private static GameSession pickedGame(int count) {
        GameSession game = new GameSession(count, SetupMode.MANUAL, new Random(7));
        game.rollForStartingOrder();
        for (PlayerColor color : COLORS.subList(0, count)) {
            game.pickColor(color);
        }
        return game;
    }
}
