package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import java.util.Optional;

public class EdgeTest {

    @Test
    public void Edge_ValidInputs_InitializesCorrectly() {
        Node node1 = new Node(0, HarborType.NONE);
        Node node2 = new Node(1, HarborType.NONE);
        Edge edge = new Edge(0, node1, node2);

        assertEquals(0, edge.getId());
        assertEquals(node1, edge.getNode1());
        assertEquals(node2, edge.getNode2());
        assertEquals(Optional.empty(), edge.getRoadColor());
        assertFalse(edge.isOccupied());
    }

    @Test
    public void Edge_Id71_InitializesCorrectly() {
        Node node1 = new Node(0, HarborType.NONE);
        Node node2 = new Node(1, HarborType.NONE);
        Edge edge = new Edge(71, node1, node2);

        assertEquals(71, edge.getId());
    }

    @Test
    public void Edge_IdMinusOne_ThrowsIllegalArgumentException() {
        Node node1 = new Node(0, HarborType.NONE);
        Node node2 = new Node(1, HarborType.NONE);

        Exception exception = assertThrows(IllegalArgumentException.class, () -> new Edge(-1, node1, node2));

        assertEquals("ID must be between 0 and 71", exception.getMessage());
    }

    @Test
    public void Edge_Id72_ThrowsIllegalArgumentException() {
        Node node1 = new Node(0, HarborType.NONE);
        Node node2 = new Node(1, HarborType.NONE);

        Exception exception = assertThrows(IllegalArgumentException.class, () -> new Edge(72, node1, node2));

        assertEquals("ID must be between 0 and 71", exception.getMessage());
    }

    @Test
    public void Edge_Node1Null_ThrowsIllegalArgumentException() {
        Node node2 = new Node(1, HarborType.NONE);

        Exception exception = assertThrows(IllegalArgumentException.class, () -> new Edge(0, null, node2));

        assertEquals("Node cannot be null", exception.getMessage());
    }

    @Test
    public void Edge_Node2Null_ThrowsIllegalArgumentException() {
        Node node1 = new Node(0, HarborType.NONE);

        Exception exception = assertThrows(IllegalArgumentException.class, () -> new Edge(0, node1, null));

        assertEquals("Node cannot be null", exception.getMessage());
    }

    @Test
    public void setRoadColor_ValidColor_UpdatesRoadColor() {
        Edge edge = new Edge(0, new Node(0, HarborType.NONE), new Node(1, HarborType.NONE));

        edge.setRoadColor(PlayerColor.BLUE);

        assertEquals(Optional.of(PlayerColor.BLUE), edge.getRoadColor());
    }

    @Test
    public void setRoadColor_null_ThrowsIllegalArgumentException() {
        Edge edge = new Edge(0, new Node(0, HarborType.NONE), new Node(1, HarborType.NONE));

        Exception exception = assertThrows(IllegalArgumentException.class, () -> edge.setRoadColor(null));

        assertEquals("roadColor cannot be null", exception.getMessage());
    }

    @Test
    public void isOccupied_RoadColorNull_ReturnsFalse() {
        Edge edge = new Edge(0, new Node(0, HarborType.NONE), new Node(1, HarborType.NONE));

        assertFalse(edge.isOccupied());
    }

    @Test
    public void isOccupied_RoadColorAssigned_ReturnsTrue() {
        Edge edge = new Edge(0, new Node(0, HarborType.NONE), new Node(1, HarborType.NONE));
        edge.setRoadColor(PlayerColor.BLUE);

        assertTrue(edge.isOccupied());
    }

    @Test
    public void GetOppositeNode_Node1Provided_ReturnsNode2() {
        Node node1 = new Node(0, HarborType.NONE);
        Node node2 = new Node(1, HarborType.NONE);
        Edge edge = new Edge(0, node1, node2);

        Node opposite = edge.getOppositeNode(node1);

        assertEquals(node2, opposite);
    }

    @Test
    public void GetOppositeNode_Node2Provided_ReturnsNode1() {
        Node node1 = new Node(0, HarborType.NONE);
        Node node2 = new Node(1, HarborType.NONE);
        Edge edge = new Edge(0, node1, node2);

        Node opposite = edge.getOppositeNode(node2);

        assertEquals(node1, opposite);
    }

    @Test
    public void GetOppositeNode_UnrelatedNode_ThrowsIllegalArgumentException() {
        Node node1 = new Node(0, HarborType.NONE);
        Node node2 = new Node(1, HarborType.NONE);
        Node unrelatedNode = new Node(2, HarborType.NONE);
        Edge edge = new Edge(0, node1, node2);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> edge.getOppositeNode(unrelatedNode));

        assertEquals("Node 2 is not an endpoint of edge 0", exception.getMessage());
    }

    @Test
    public void GetOppositeNode_NullNode_ThrowsIllegalArgumentException() {
        Node node1 = new Node(0, HarborType.NONE);
        Node node2 = new Node(1, HarborType.NONE);
        Edge edge = new Edge(0, node1, node2);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> edge.getOppositeNode(null));

        assertEquals("Node cannot be null", exception.getMessage());
    }
}
