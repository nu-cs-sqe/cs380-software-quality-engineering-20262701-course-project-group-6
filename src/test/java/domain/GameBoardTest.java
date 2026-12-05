package domain;

import static domain.PlayerColor.ORANGE;
import static domain.PlayerColor.RED;
import static domain.PlayerColor.WHITE;
import static domain.PlayerColor.BLUE;
import static domain.ResourceCardType.ORE;
import static domain.ResourceCardType.WOOL;
import static domain.ResourceCardType.GRAIN;
import static domain.ResourceCardType.BRICK;
import static domain.ResourceCardType.LUMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.Set;
import java.util.LinkedHashMap;
import org.junit.jupiter.api.Test;

class GameBoardTest {
    private static final int EXPECTED_TILES = 19;
    private static final int EXPECTED_NODES = 54;
    private static final int EXPECTED_EDGES = 72;
    private static final int EXPECTED_HARBOR_NODES = 18;
    private static final int BEGINNER_ROBBER_TILE = 9;
    private static final int TOP_LEFT_NODE = 0;
    private static final int TOP_LEFT_INCIDENT_EDGE_1 = 0;
    private static final int TOP_LEFT_INCIDENT_EDGE_2 = 6;
    private static final int GRAIN_HARBOR_NODE = 3;
    private static final int ORE_HARBOR_NODE = 14;
    private static final int LUMBER_HARBOR_NODE = 17;
    private static final int WOOL_HARBOR_NODE = 45;
    private static final int DESERT_ADJACENT_NODE = 33;
    private static final int WHITE_STAR_NODE = 19;
    private static final int THREE_FOR_ONE_SOUTH_NODE = 50;
    private static final int BOTTOM_RIGHT_NODE = 53;
    private static final int BOTTOM_RIGHT_INCIDENT_EDGE_1 = 65;
    private static final int BOTTOM_RIGHT_INCIDENT_EDGE_2 = 71;
    private static final int RED_ROAD_EDGE = 13;
    private static final int ORANGE_ROAD_EDGE = 15;
    private static final int MISSING_TILE_GAP_ID = 99;
    private static final int SAMPLE_DICE = 6;
    private static final int INVALID_LOW_ID = -1;
    private static final int INVALID_HIGH_NODE_ID = 54;
    private static final int MAX_ADJACENT_TILES_PER_NODE = 3;

    @Test
    void GenerateBoard_ValidBeginnerLayoutAndPlacements_BuildsFullGraphAndHarbors() {
        BeginnerLayout layout = new BeginnerLayout();
        BeginnerPlacements placements = BeginnerPlacements.forFourPlayers();

        GameBoard gameBoard = new GameBoard(layout, placements);
        List<Tile> tiles = gameBoard.getTiles();
        List<Node> nodes = gameBoard.getNodes();
        List<Edge> edges = gameBoard.getEdges();

        assertEquals(EXPECTED_TILES, tiles.size());
        assertEquals(EXPECTED_NODES, nodes.size());
        assertEquals(EXPECTED_EDGES, edges.size());
        assertEquals(EXPECTED_HARBOR_NODES, gameBoard.getHarborNodes().size());
        assertEquals(BEGINNER_ROBBER_TILE, gameBoard.getRobberTileId());
        assertEquals(HarborType.GENERIC_THREE_FOR_ONE, gameBoard.getNodes().get(TOP_LEFT_NODE).getHarborType());
        assertEquals(HarborType.GRAIN_TWO_FOR_ONE, gameBoard.getNodes().get(GRAIN_HARBOR_NODE).getHarborType());
        assertEquals(HarborType.ORE_TWO_FOR_ONE, gameBoard.getNodes().get(ORE_HARBOR_NODE).getHarborType());
        assertEquals(HarborType.LUMBER_TWO_FOR_ONE, gameBoard.getNodes().get(LUMBER_HARBOR_NODE).getHarborType());
        assertEquals(HarborType.GENERIC_THREE_FOR_ONE,
                gameBoard.getNodes().get(THREE_FOR_ONE_SOUTH_NODE).getHarborType());
        assertEquals(HarborType.NONE, gameBoard.getNodes().get(DESERT_ADJACENT_NODE).getHarborType());
        assertTrue(gameBoard.getNodes().get(WHITE_STAR_NODE).isOccupied());
        assertEquals(TOP_LEFT_INCIDENT_EDGE_1, nodes.get(TOP_LEFT_NODE).getIncidentEdges().get(0).getId());
        assertEquals(TOP_LEFT_INCIDENT_EDGE_2, nodes.get(TOP_LEFT_NODE).getIncidentEdges().get(1).getId());
        assertEquals(BOTTOM_RIGHT_INCIDENT_EDGE_1, nodes.get(BOTTOM_RIGHT_NODE).getIncidentEdges().get(0).getId());
        assertEquals(BOTTOM_RIGHT_INCIDENT_EDGE_2, nodes.get(BOTTOM_RIGHT_NODE).getIncidentEdges().get(1).getId());
        assertEquals(Optional.of(RED), edges.get(RED_ROAD_EDGE).getRoadColor());
        assertEquals(Optional.of(ORANGE), edges.get(ORANGE_ROAD_EDGE).getRoadColor());
    }

    @Test
    void GenerateBoard_ValidBeginnerLayout_AllEdgesTilesAndHarborsHaveConsistentTopology() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        List<Tile> tiles = gameBoard.getTiles();
        List<Edge> edges = gameBoard.getEdges();
        List<Node> nodes = gameBoard.getNodes();
        Map<Integer, HarborType> harborNodes = gameBoard.getHarborNodes();

        assertEquals(EXPECTED_EDGES, edges.size());
        for (Edge edge : edges) {
            Node first = edge.getNode1();
            Node second = edge.getNode2();
            boolean sharesTile = tiles.stream()
                    .anyMatch(tile -> tile.getCornerNodes().contains(first)
                            && tile.getCornerNodes().contains(second));
            assertTrue(sharesTile,
                    "Edge " + edge.getId() + " endpoints " + first.getId() + ", " + second.getId()
                            + " do not share a tile");
        }

        for (Node node : nodes) {
            long adjacentTileCount = tiles.stream().filter(tile -> tile.getCornerNodes().contains(node)).count();
            assertTrue(adjacentTileCount >= 1 && adjacentTileCount <= MAX_ADJACENT_TILES_PER_NODE);
            HarborType expectedHarbor = harborNodes.getOrDefault(node.getId(), HarborType.NONE);
            assertEquals(expectedHarbor, node.getHarborType());
            if (expectedHarbor != HarborType.NONE) {
                assertTrue(adjacentTileCount < MAX_ADJACENT_TILES_PER_NODE,
                        "Harbor node " + node.getId() + " should be on perimeter, not 3 tiles");
            }
        }
    }

    @Test
    void GenerateBoard_NullLayout_ThrowsIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameBoard(null, BeginnerPlacements.forFourPlayers()));

        assertEquals("layout cannot be null", exception.getMessage());
    }

    @Test
    void GenerateBoard_NullPlacements_ThrowsIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameBoard(new BeginnerLayout(), null));

        assertEquals("placements cannot be null", exception.getMessage());
    }

    @Test
    void GenerateBoard_NullTileMapInLayout_ThrowsIllegalArgumentException() {
        TileLayout nullMapLayout = () -> null;

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameBoard(nullMapLayout, BeginnerPlacements.forFourPlayers()));

        assertEquals("layout tiles cannot be null", exception.getMessage());
    }

    @Test
    void GenerateBoard_TooFewTiles_ThrowsIllegalArgumentException() {
        TileLayout eighteenTiles = stubLayoutWithTileCount(EXPECTED_TILES - 1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameBoard(eighteenTiles, BeginnerPlacements.forFourPlayers()));

        assertEquals("Expected 19 tiles, got 18", exception.getMessage());
    }

    @Test
    void GenerateBoard_TooManyTiles_ThrowsIllegalArgumentException() {
        TileLayout twentyTiles = stubLayoutWithTileCount(EXPECTED_TILES + 1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameBoard(twentyTiles, BeginnerPlacements.forFourPlayers()));

        assertEquals("Expected 19 tiles, got 20", exception.getMessage());
    }

    @Test
    void GenerateBoard_MissingTileIdKey_ThrowsIllegalArgumentException() {
        Map<Integer, TileSetup> incompleteMap = new LinkedHashMap<>();
        for (int i = 0; i < EXPECTED_TILES - 1; i++) {
            incompleteMap.put(i, new TileSetup(ORE, SAMPLE_DICE));
        }
        incompleteMap.put(MISSING_TILE_GAP_ID, new TileSetup(ORE, SAMPLE_DICE));
        TileLayout gappedLayout = () -> incompleteMap;

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameBoard(gappedLayout, BeginnerPlacements.forFourPlayers()));

        assertEquals("Missing tile setup for tileId " + (EXPECTED_TILES - 1), exception.getMessage());
    }

    @Test
    void GetAdjacentResources_CoastalBoundaryNodes_ReturnsSingleResource() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(List.of(ORE), gameBoard.getAdjacentResources(TOP_LEFT_NODE));
        assertEquals(List.of(WOOL), gameBoard.getAdjacentResources(BOTTOM_RIGHT_NODE));
    }

    @Test
    void GetAdjacentResources_InteriorNode_ReturnsThreeResourcesInTileOrder() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());;

        assertEquals(List.of(GRAIN, BRICK, LUMBER), gameBoard.getAdjacentResources(WHITE_STAR_NODE));
    }

    @Test
    void GetAdjacentResources_NodeBorderingDesert_ExcludesDesert() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(List.of(LUMBER, GRAIN), gameBoard.getAdjacentResources(DESERT_ADJACENT_NODE));
    }

    @Test
    void GetAdjacentResources_NegativeNodeId_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertThrows(IllegalArgumentException.class, () -> gameBoard.getAdjacentResources(INVALID_LOW_ID));
    }

    @Test
    void GetAdjacentResources_NodeIdAboveMax_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertThrows(IllegalArgumentException.class, () -> gameBoard.getAdjacentResources(INVALID_HIGH_NODE_ID));
    }

    @Test
    void GetStartingResources_White_ReturnsMatchingIllustrationAResources() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(List.of(GRAIN, BRICK, LUMBER), gameBoard.getStartingResources(WHITE));
    }

    @Test
    void GetStartingResources_Red_ReturnsMatchingIllustrationAResources() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(List.of(GRAIN, LUMBER, LUMBER), gameBoard.getStartingResources(RED));
    }

    @Test
    void GetStartingResources_Blue_ReturnsMatchingIllustrationAResources() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(List.of(LUMBER, ORE, BRICK), gameBoard.getStartingResources(BLUE));
    }

    @Test
    void GetStartingResources_Orange_ReturnsMatchingIllustrationAResources() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(List.of(ORE, GRAIN, GRAIN), gameBoard.getStartingResources(ORANGE));
    }

    @Test
    void GetStartingResources_NullColor_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getStartingResources(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    void GetStartingResources_OmittedColorInThreePlayerGame_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forThreePlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getStartingResources(RED));

        assertEquals("RED has no 2nd starting settlement on this board", exception.getMessage());
    }

    @Test
    void GetStartingResourceNodes_ThreePlayers_ReturnsEachColorsStarredNodeWithoutRed() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forThreePlayers());

        assertEquals(Map.of(ORANGE, 42, BLUE, 40, WHITE, 19), gameBoard.getStartingResourceNodes());
    }

    @Test
    void GetProduction_TwoRolled_RedOwedOneWool() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Map.of(WOOL, Map.of(RED, 1)), gameBoard.getProduction(2));
    }

    @Test
    void GetProduction_TwelveRolled_WhiteOwedOneGrain() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Map.of(GRAIN, Map.of(WHITE, 1)), gameBoard.getProduction(12));
    }

    @Test
    void GetProduction_TotalBelowTwo_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getProduction(1));

        assertEquals("Dice total must be between 2 and 12 (was 1)", exception.getMessage());
    }

    @Test
    void GetProduction_TotalAboveTwelve_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getProduction(13));

        assertEquals("Dice total must be between 2 and 12 (was 13)", exception.getMessage());
    }

    @Test
    void GetProduction_EightRolled_TwoHexesPayThreeSettlements() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        Map<ResourceCardType, Map<PlayerColor, Integer>> production = gameBoard.getProduction(8);

        assertEquals(Map.of(ORE, Map.of(WHITE, 1), LUMBER, Map.of(RED, 1, BLUE, 1)), production);
    }

    @Test
    void GetProduction_RedCityOnWoolHex_RedOwedTwoWool() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getNodes().get(10).placeBuilding(BuildingType.CITY, RED);

        assertEquals(Map.of(WOOL, Map.of(RED, 2)), gameBoard.getProduction(2));
    }

    @Test
    void GetProduction_TwoRedSettlementsOnWoolHex_AmountsAddUp() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getNodes().get(4).placeBuilding(BuildingType.SETTLEMENT, RED);

        assertEquals(Map.of(WOOL, Map.of(RED, 2)), gameBoard.getProduction(2));
    }

    @Test
    void GetProduction_ThreePlayersTwoRolled_NobodyOnTheHexOwedNothing() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forThreePlayers());

        assertEquals(Map.of(), gameBoard.getProduction(2));
    }

    @Test
    void GetProduction_SevenRolled_DesertOwesNothing() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Map.of(), gameBoard.getProduction(7));
    }

    @Test
    void GetRoadSpots_Red_EdgesConnectedToRedsPieces() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Set.of(7, 12, 14, 20, 34, 40, 42, 50), gameBoard.getRoadSpots(RED));
    }

    @Test
    void GetRoadSpots_BlueRoadEndsAtWhitesSettlement_CannotContinueThroughIt() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getEdges().get(46).setRoadColor(BLUE);

        assertEquals(Set.of(45, 50, 55, 57, 59, 60, 63), gameBoard.getRoadSpots(BLUE));
    }

    @Test
    void GetRoadSpots_NullColor_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getRoadSpots(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    void GetSettlementSpots_RedAtStart_NoneBecauseEveryReachableCornerIsNextToABuilding() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Set.of(), gameBoard.getSettlementSpots(RED));
    }

    @Test
    void GetSettlementSpots_RedRoadReachesFreeCorner_ThatCornerIsLegal() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getEdges().get(42).setRoadColor(RED);

        assertEquals(Set.of(31), gameBoard.getSettlementSpots(RED));
    }

    @Test
    void GetSettlementSpots_RedRoadReachesOrangesSettlement_OccupiedCornerNotLegal() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getEdges().get(16).setRoadColor(RED);

        assertEquals(Set.of(), gameBoard.getSettlementSpots(RED));
    }

    @Test
    void GetSettlementSpots_NullColor_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getSettlementSpots(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    void GetCitySpots_Red_RedsSettlements() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Set.of(10, 29), gameBoard.getCitySpots(RED));
    }

    @Test
    void GetCitySpots_RedCityOnTen_OnlyTheOtherSettlement() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getNodes().get(10).placeBuilding(BuildingType.CITY, RED);

        assertEquals(Set.of(29), gameBoard.getCitySpots(RED));
    }

    @Test
    void GetCitySpots_NullColor_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getCitySpots(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    void BuildRoad_LegalEdge_PlacesRoadAndOpensSettlementSpot() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        gameBoard.buildRoad(42, RED);

        assertEquals(Optional.of(RED), gameBoard.getEdges().get(42).getRoadColor());
        assertEquals(Set.of(31), gameBoard.getSettlementSpots(RED));
    }

    @Test
    void BuildRoad_UnconnectedEdge_ThrowsIllegalStateException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> gameBoard.buildRoad(0, RED));

        assertEquals("Edge 0 is not a legal spot for a RED road", exception.getMessage());
        assertEquals(Optional.empty(), gameBoard.getEdges().get(0).getRoadColor());
    }

    @Test
    void BuildRoad_EdgeAboveMax_ThrowsIllegalStateException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> gameBoard.buildRoad(72, RED));

        assertEquals("Edge 72 is not a legal spot for a RED road", exception.getMessage());
    }

    @Test
    void BuildRoad_NegativeEdge_ThrowsIllegalStateException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> gameBoard.buildRoad(-1, RED));

        assertEquals("Edge -1 is not a legal spot for a RED road", exception.getMessage());
    }

    @Test
    void BuildSettlement_LegalCorner_PlacesSettlement() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getEdges().get(42).setRoadColor(RED);

        gameBoard.buildSettlement(31, RED);

        Node corner = gameBoard.getNodes().get(31);
        assertEquals(BuildingType.SETTLEMENT, corner.getBuildingType());
        assertEquals(Optional.of(RED), corner.getBuildingColor());
    }

    @Test
    void BuildSettlement_CornerNextToABuilding_ThrowsIllegalStateException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> gameBoard.buildSettlement(11, RED));

        assertEquals("Node 11 is not a legal spot for a RED settlement", exception.getMessage());
        assertEquals(BuildingType.NONE, gameBoard.getNodes().get(11).getBuildingType());
    }

    @Test
    void BuildCity_OwnSettlement_PlacesCity() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        gameBoard.buildCity(10, RED);

        Node corner = gameBoard.getNodes().get(10);
        assertEquals(BuildingType.CITY, corner.getBuildingType());
        assertEquals(Optional.of(RED), corner.getBuildingColor());
    }

    @Test
    void BuildCity_OpponentsSettlement_ThrowsIllegalStateException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> gameBoard.buildCity(13, RED));

        assertEquals("Node 13 is not a legal spot for a RED city", exception.getMessage());
        assertEquals(Optional.of(ORANGE), gameBoard.getNodes().get(13).getBuildingColor());
        assertEquals(BuildingType.SETTLEMENT, gameBoard.getNodes().get(13).getBuildingType());
    }

    @Test
    void MoveRobber_FirstTile_RobberOnTileZero() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        gameBoard.moveRobber(0);

        assertEquals(0, gameBoard.getRobberTileId());
    }

    @Test
    void MoveRobber_LastTile_RobberOnTileEighteen() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        gameBoard.moveRobber(18);

        assertEquals(18, gameBoard.getRobberTileId());
    }

    @Test
    void MoveRobber_TileBelowRange_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.moveRobber(-1));

        assertEquals("Tile id must be between 0 and 18 (was -1)", exception.getMessage());
        assertEquals(BEGINNER_ROBBER_TILE, gameBoard.getRobberTileId());
    }

    @Test
    void MoveRobber_TileAboveRange_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.moveRobber(19));

        assertEquals("Tile id must be between 0 and 18 (was 19)", exception.getMessage());
        assertEquals(BEGINNER_ROBBER_TILE, gameBoard.getRobberTileId());
    }

    @Test
    void MoveRobber_SameTile_ThrowsIllegalStateException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> gameBoard.moveRobber(BEGINNER_ROBBER_TILE));

        assertEquals("The robber is already on tile 9", exception.getMessage());
    }

    @Test
    void GetColorsNextTo_Desert_ReturnsEmptySet() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Set.of(), gameBoard.getColorsNextTo(BEGINNER_ROBBER_TILE));
    }

    @Test
    void GetColorsNextTo_FirstTile_ReturnsRed() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Set.of(RED), gameBoard.getColorsNextTo(0));
    }

    @Test
    void GetColorsNextTo_LastTile_ReturnsBlue() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Set.of(BLUE), gameBoard.getColorsNextTo(18));
    }

    @Test
    void GetColorsNextTo_BrickHexFour_ReturnsRedAndWhite() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(Set.of(RED, WHITE), gameBoard.getColorsNextTo(4));
    }

    @Test
    void GetColorsNextTo_TwoRedSettlements_ReturnsRedOnce() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getNodes().get(4).placeBuilding(BuildingType.SETTLEMENT, RED);

        assertEquals(Set.of(RED), gameBoard.getColorsNextTo(1));
    }

    @Test
    void GetColorsNextTo_TileBelowRange_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getColorsNextTo(-1));

        assertEquals("Tile id must be between 0 and 18 (was -1)", exception.getMessage());
    }

    @Test
    void GetColorsNextTo_TileAboveRange_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getColorsNextTo(19));

        assertEquals("Tile id must be between 0 and 18 (was 19)", exception.getMessage());
    }

    @Test
    void GetColorsNextTo_RedCity_ReturnsRed() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getNodes().get(10).placeBuilding(BuildingType.CITY, RED);

        assertEquals(Set.of(RED), gameBoard.getColorsNextTo(0));
    }

    @Test
    void GetProduction_RobberOnBrickHex_OnlyOtherHexPays() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.moveRobber(4);

        assertEquals(Map.of(GRAIN, Map.of(ORANGE, 1)), gameBoard.getProduction(6));
    }

    @Test
    void Constructor_NoDesertInLayout_RobberStartsOnTileZero() {
        TileLayout noDesert = stubLayoutWithTileCount(EXPECTED_TILES);

        GameBoard gameBoard = new GameBoard(noDesert, BeginnerPlacements.forFourPlayers());

        assertEquals(0, gameBoard.getRobberTileId());
    }

    @Test
    void GetLongestRoadLength_TwoDisconnectedSingleRoads_ReturnsOne() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        assertEquals(1, gameBoard.getLongestRoadLength(RED));
    }

    @Test
    void GetLongestRoadLength_FiveConnectedSegments_ReturnsFive() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getEdges().get(42).setRoadColor(RED);
        gameBoard.getEdges().get(43).setRoadColor(RED);
        gameBoard.getEdges().get(44).setRoadColor(RED);
        gameBoard.getEdges().get(36).setRoadColor(RED);

        assertEquals(5, gameBoard.getLongestRoadLength(RED));
    }

    @Test
    void GetLongestRoadLength_BranchingRoads_DoesNotSumBranches() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getEdges().get(42).setRoadColor(RED);
        gameBoard.getEdges().get(50).setRoadColor(RED);

        assertEquals(2, gameBoard.getLongestRoadLength(RED));
    }

    @Test
    void GetLongestRoadLength_LoopOfSixEdges_CountsEachEdgeOnce() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        int[] loopEdges = {0, 1, 7, 12, 11, 6};
        for (int edgeId : loopEdges) {
            gameBoard.getEdges().get(edgeId).setRoadColor(BLUE);
        }

        assertEquals(6, gameBoard.getLongestRoadLength(BLUE));
    }

    @Test
    void GetLongestRoadLength_OpponentBuildingOnIntermediateNode_BlocksContinuationThroughNode() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getEdges().get(57).setRoadColor(BLUE);
        gameBoard.getEdges().get(51).setRoadColor(BLUE);

        assertEquals(2, gameBoard.getLongestRoadLength(BLUE));
    }

    @Test
    void GetLongestRoadLength_FifteenConnectedSegments_ReturnsFifteen() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());
        gameBoard.getEdges().get(31).setRoadColor(WHITE);
        gameBoard.getEdges().get(22).setRoadColor(WHITE);
        gameBoard.getEdges().get(17).setRoadColor(WHITE);
        gameBoard.getEdges().get(9).setRoadColor(WHITE);
        gameBoard.getEdges().get(5).setRoadColor(WHITE);
        gameBoard.getEdges().get(4).setRoadColor(WHITE);
        gameBoard.getEdges().get(3).setRoadColor(WHITE);
        gameBoard.getEdges().get(2).setRoadColor(WHITE);
        gameBoard.getEdges().get(1).setRoadColor(WHITE);
        gameBoard.getEdges().get(0).setRoadColor(WHITE);
        gameBoard.getEdges().get(6).setRoadColor(WHITE);
        gameBoard.getEdges().get(10).setRoadColor(WHITE);
        gameBoard.getEdges().get(18).setRoadColor(WHITE);
        gameBoard.getEdges().get(23).setRoadColor(WHITE);
        assertEquals(15, gameBoard.getLongestRoadLength(WHITE));
    }

    @Test
    void GetLongestRoadLength_NullColor_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getLongestRoadLength(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    void GetHarbors_SettlementsOnNonHarborNodes_ReturnsEmptySet() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forThreePlayers());

        assertEquals(Set.of(), gameBoard.getHarbors(RED));
    }

    @Test
    void GetHarbors_SettlementOnGrainHarbor_ReturnsGrainTwoForOne() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forThreePlayers());
        gameBoard.getNodes().get(GRAIN_HARBOR_NODE).placeBuilding(BuildingType.SETTLEMENT, RED);

        assertEquals(Set.of(HarborType.GRAIN_TWO_FOR_ONE), gameBoard.getHarbors(RED));
    }

    @Test
    void GetHarbors_CityOnOreHarbor_ReturnsOreTwoForOne() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forThreePlayers());
        gameBoard.getNodes().get(ORE_HARBOR_NODE).placeBuilding(BuildingType.CITY, RED);

        assertEquals(Set.of(HarborType.ORE_TWO_FOR_ONE), gameBoard.getHarbors(RED));
    }

    @Test
    void GetHarbors_MultipleMatchingAndGenericHarbors_ReturnsDistinctHarborsAndUnmodifiableSet() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forThreePlayers());
        gameBoard.getNodes().get(GRAIN_HARBOR_NODE).placeBuilding(BuildingType.SETTLEMENT, RED);
        gameBoard.getNodes().get(THREE_FOR_ONE_SOUTH_NODE).placeBuilding(BuildingType.SETTLEMENT, RED);
        gameBoard.getNodes().get(TOP_LEFT_NODE).placeBuilding(BuildingType.SETTLEMENT, RED);

        Set<HarborType> harbors = gameBoard.getHarbors(RED);

        assertEquals(Set.of(HarborType.GRAIN_TWO_FOR_ONE, HarborType.GENERIC_THREE_FOR_ONE), harbors);
        assertThrows(UnsupportedOperationException.class, () -> harbors.add(HarborType.ORE_TWO_FOR_ONE));
    }

    @Test
    void GetHarbors_OpponentBuildingOnHarbor_DoesNotGrantAccessToOtherColor() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forThreePlayers());
        gameBoard.getNodes().get(WOOL_HARBOR_NODE).placeBuilding(BuildingType.SETTLEMENT, BLUE);

        assertEquals(Set.of(), gameBoard.getHarbors(RED));
    }

    @Test
    void GetHarbors_NullColor_ThrowsIllegalArgumentException() {
        GameBoard gameBoard = new GameBoard(new BeginnerLayout(), BeginnerPlacements.forFourPlayers());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> gameBoard.getHarbors(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    private TileLayout stubLayoutWithTileCount(int count) {
        Map<Integer, TileSetup> map = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            map.put(i, new TileSetup(ORE, SAMPLE_DICE));
        }
        return () -> map;
    }
}