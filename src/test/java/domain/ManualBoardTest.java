package domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
}
