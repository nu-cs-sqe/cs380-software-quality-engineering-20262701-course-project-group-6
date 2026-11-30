package domain;

import java.util.Optional;

public class Edge {
    private static final int MAX_EDGE_ID = 71; // Total of 72 edges on Catan board
    private final int id;
    private final Node node1;
    private final Node node2;
    private PlayerColor roadColor;

    public Edge(int id, Node node1, Node node2) {
        if (id >= 0 && id <= MAX_EDGE_ID) {
            this.id = id;
        } else {
            throw new IllegalArgumentException("ID must be between 0 and 71");
        }

        if (node1 != null && node2 != null) {
            this.node1 = node1;
            this.node2 = node2;
        } else {
            throw new IllegalArgumentException("Node cannot be null");
        }

        this.roadColor = null;
    }

    public int getId() {
        return id;
    }

    public Node getNode1() {
        return node1;
    }

    public Node getNode2() {
        return node2;
    }

    public Optional<PlayerColor> getRoadColor() {
        return Optional.ofNullable(roadColor);
    }

    public boolean isOccupied() {
        return roadColor != null;
    }

    public Node getOppositeNode(Node node) {
        if (node == null) {
            throw new IllegalArgumentException("Node cannot be null");
        } else if (node.equals(node1)) {
            return node2;
        } else if (node.equals(node2)) {
            return node1;
        } else {
            throw new IllegalArgumentException("Node " + node.getId() + " is not an endpoint of edge " + id);
        }
    }

    void setRoadColor(PlayerColor roadColor) {
        if  (roadColor != null) {
            this.roadColor = roadColor;
        } else {
            throw new IllegalArgumentException("roadColor cannot be null");
        }
    }
}
