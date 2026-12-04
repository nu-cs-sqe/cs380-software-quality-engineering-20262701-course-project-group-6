package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManualBoardTest {
    @Test
    void Constructor_LayoutOnly_StartsWithEmptyFixedBoard() {
        GameBoard board = new GameBoard(new BeginnerLayout());

        assertEquals(54, board.getNodes().size());
        assertEquals(72, board.getEdges().size());
        assertEquals(19, board.getTiles().size());
        assertEquals(18, board.getHarborNodes().size());
        assertEquals(9, board.getRobberTileId());
        assertTrue(board.getNodes().stream().noneMatch(Node::isOccupied));
        assertTrue(board.getEdges().stream().noneMatch(Edge::isOccupied));
        assertTrue(board.getStartingResourceNodes().isEmpty());
    }

    @Test
    void Constructor_NullLayout_ThrowsIllegalArgumentException() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> new GameBoard(null));

        assertEquals("layout cannot be null", error.getMessage());
    }

    @Test
    void GetSetupSettlementSpots_EmptyThenOccupied_EnforcesDistanceWithoutRoads() {
        GameBoard board = new GameBoard(new BeginnerLayout());
        Set<Integer> original = board.getSetupSettlementSpots();
        assertEquals(54, original.size());
        board.placeSetupSettlement(0, PlayerColor.WHITE);

        Set<Integer> spots = board.getSetupSettlementSpots();
        assertEquals(51, spots.size());
        assertTrue(spots.contains(53));
        assertTrue(spots.stream().noneMatch(Set.of(0, 1, 8)::contains));
        spots.clear();
        assertEquals(51, board.getSetupSettlementSpots().size());
        assertEquals(54, original.size());
    }

    @Test
    void PlaceSetupSettlement_NullColor_LeavesBoardUnchanged() {
        GameBoard board = new GameBoard(new BeginnerLayout());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> board.placeSetupSettlement(0, null));

        assertEquals("Player color is required", error.getMessage());
        assertEquals(54, board.getSetupSettlementSpots().size());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 54})
    void PlaceSetupSettlement_InvalidNodeId_LeavesBoardUnchanged(int nodeId) {
        assertSettlementRejected(nodeId);
    }

    @Test
    void PlaceSetupSettlement_OccupiedNode_LeavesBoardUnchanged() {
        assertSettlementRejected(0);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 8})
    void PlaceSetupSettlement_NeighborOccupied_LeavesBoardUnchanged(int nodeId) {
        assertSettlementRejected(nodeId);
    }

    @Test
    void PlaceSetupSettlement_FirstAtNodeZero_DoesNotRecordResourceStar() {
        GameBoard board = new GameBoard(new BeginnerLayout());

        board.placeSetupSettlement(0, PlayerColor.WHITE);

        assertEquals(Optional.of(PlayerColor.WHITE), board.getNodes().get(0).getBuildingColor());
        assertEquals(BuildingType.SETTLEMENT, board.getNodes().get(0).getBuildingType());
        assertTrue(board.getStartingResourceNodes().isEmpty());
    }

    @Test
    void PlaceSetupSettlement_SecondAtLastNode_RecordsResourceStar() {
        GameBoard board = new GameBoard(new BeginnerLayout());
        board.placeSetupSettlement(0, PlayerColor.WHITE);

        board.placeSetupSettlement(53, PlayerColor.WHITE);

        assertEquals(Map.of(PlayerColor.WHITE, 53), board.getStartingResourceNodes());
        assertEquals(board.getAdjacentResources(53), board.getStartingResources(PlayerColor.WHITE));
    }

    @Test
    void PlaceSetupSettlement_ThirdSettlement_ThrowsWithoutChangingStar() {
        GameBoard board = new GameBoard(new BeginnerLayout());
        board.placeSetupSettlement(0, PlayerColor.WHITE);
        board.placeSetupSettlement(53, PlayerColor.WHITE);

        assertThrows(IllegalStateException.class, () -> board.placeSetupSettlement(6, PlayerColor.WHITE));

        assertEquals(2, board.getNodes().stream().filter(Node::isOccupied).count());
        assertEquals(Map.of(PlayerColor.WHITE, 53), board.getStartingResourceNodes());
    }

    @Test
    void GetSetupRoadSpots_TwoOrThreeIncidentEdges_ExcludesOccupiedEdges() {
        GameBoard board = new GameBoard(new BeginnerLayout());
        assertEquals(Set.of(0, 6), board.getSetupRoadSpots(0));
        assertEquals(Set.of(6, 10, 11), board.getSetupRoadSpots(8));
        board.placeSetupSettlement(0, PlayerColor.WHITE);
        board.placeSetupRoad(0, 0, PlayerColor.WHITE);

        Set<Integer> spots = board.getSetupRoadSpots(0);
        assertEquals(Set.of(6), spots);
        spots.clear();
        assertEquals(Set.of(6), board.getSetupRoadSpots(0));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 54})
    void GetSetupRoadSpots_InvalidNodeId_ThrowsIllegalArgumentException(int nodeId) {
        GameBoard board = new GameBoard(new BeginnerLayout());

        assertThrows(IllegalArgumentException.class, () -> board.getSetupRoadSpots(nodeId));
    }

    @Test
    void PlaceSetupRoad_FirstAndLastEdge_BelongToTheirSettlementsOwner() {
        GameBoard board = new GameBoard(new BeginnerLayout());
        board.placeSetupSettlement(0, PlayerColor.WHITE);
        board.placeSetupSettlement(53, PlayerColor.WHITE);

        board.placeSetupRoad(0, 0, PlayerColor.WHITE);
        board.placeSetupRoad(71, 53, PlayerColor.WHITE);

        assertEquals(Optional.of(PlayerColor.WHITE), board.getEdges().get(0).getRoadColor());
        assertEquals(Optional.of(PlayerColor.WHITE), board.getEdges().get(71).getRoadColor());
    }

    @Test
    void PlaceSetupRoad_OccupiedEdge_LeavesRoadsUnchanged() {
        assertRoadRejected(0, 0);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 71})
    void PlaceSetupRoad_DisconnectedEdge_LeavesRoadsUnchanged(int edgeId) {
        assertRoadRejected(0, edgeId);
    }

    @Test
    void PlaceSetupRoad_OpponentSettlement_LeavesRoadsUnchanged() {
        assertRoadRejected(6, 9);
    }

    @Test
    void PlaceSetupRoad_EmptyIntersection_LeavesRoadsUnchanged() {
        assertRoadRejected(3, 3);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 72})
    void PlaceSetupRoad_InvalidEdgeId_LeavesRoadsUnchanged(int edgeId) {
        assertRoadRejected(0, edgeId);
    }

    @Test
    void PlaceSetupRoad_NullColor_LeavesRoadsUnchanged() {
        GameBoard board = new GameBoard(new BeginnerLayout());
        board.placeSetupSettlement(0, PlayerColor.WHITE);

        assertThrows(IllegalArgumentException.class, () -> board.placeSetupRoad(0, 0, null));

        assertTrue(board.getEdges().stream().noneMatch(Edge::isOccupied));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 54})
    void PlaceSetupRoad_InvalidNodeId_LeavesRoadsUnchanged(int nodeId) {
        GameBoard board = new GameBoard(new BeginnerLayout());
        board.placeSetupSettlement(0, PlayerColor.WHITE);

        assertThrows(IllegalArgumentException.class, () -> board.placeSetupRoad(0, nodeId, PlayerColor.WHITE));

        assertTrue(board.getEdges().stream().noneMatch(Edge::isOccupied));
    }

    @Test
    void GetLongestRoadLength_EmptyManualBoard_ReturnsZeroForEveryColor() {
        GameBoard board = new GameBoard(new BeginnerLayout());

        for (PlayerColor color : PlayerColor.values()) {
            assertEquals(0, board.getLongestRoadLength(color));
        }
        assertTrue(board.getEdges().stream().noneMatch(Edge::isOccupied));
    }

    private static void assertSettlementRejected(int nodeId) {
        GameBoard board = new GameBoard(new BeginnerLayout());
        board.placeSetupSettlement(0, PlayerColor.BLUE);

        assertThrows(IllegalStateException.class, () -> board.placeSetupSettlement(nodeId, PlayerColor.WHITE));

        assertEquals(1, board.getNodes().stream().filter(Node::isOccupied).count());
        assertTrue(board.getStartingResourceNodes().isEmpty());
        assertTrue(board.getSetupSettlementSpots().contains(53));
    }

    private static void assertRoadRejected(int nodeId, int edgeId) {
        GameBoard board = new GameBoard(new BeginnerLayout());
        board.placeSetupSettlement(0, PlayerColor.WHITE);
        board.placeSetupSettlement(6, PlayerColor.BLUE);
        board.placeSetupRoad(0, 0, PlayerColor.WHITE);

        assertThrows(IllegalStateException.class, () -> board.placeSetupRoad(edgeId, nodeId, PlayerColor.WHITE));

        assertEquals(1, board.getEdges().stream().filter(Edge::isOccupied).count());
    }
}
