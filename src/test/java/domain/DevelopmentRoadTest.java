package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class DevelopmentRoadTest {
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    public void PlayRoadBuilding_BeforeOrAfterRoll_PlacesTwoFreeLegalRoads(boolean afterRoll) {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.ROAD_BUILDING);
        fixture.buyAndMature();
        GameSession game = fixture.game();
        if (afterRoll) {
            fixture.roll(2);
        }
        int brick = game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK);
        int lumber = game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER);
        game.playRoadBuilding();
        assertEquals(2, game.getFreeRoadsRemaining());
        assertEquals(0, game.getDevCardCount(PlayerColor.WHITE, DevCardType.ROAD_BUILDING));
        int first = game.getBoard().getRoadSpots(PlayerColor.WHITE).stream().min(Integer::compareTo).orElseThrow();
        game.placeFreeRoad(first);
        assertEquals(1, game.getFreeRoadsRemaining());
        int second = game.getBoard().getRoadSpots(PlayerColor.WHITE).stream().max(Integer::compareTo).orElseThrow();
        game.placeFreeRoad(second);
        assertEquals(0, game.getFreeRoadsRemaining());
        assertEquals(11, game.getRoadsRemaining(PlayerColor.WHITE));
        assertEquals(PlayerColor.WHITE, game.getBoard().getEdges().get(first).getRoadColor().orElseThrow());
        assertEquals(PlayerColor.WHITE, game.getBoard().getEdges().get(second).getRoadColor().orElseThrow());
        assertEquals(brick, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(lumber, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(afterRoll, game.hasRolledThisTurn());
        assertEquals(24, game.getDevelopmentCardsRemaining());
    }

    @Test
    public void PlaceFreeRoad_IllegalSpot_ThrowsWithoutUsingRoad() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.ROAD_BUILDING);
        fixture.buyAndMature();
        GameSession game = fixture.game();
        game.playRoadBuilding();
        assertThrows(IllegalStateException.class, () -> game.placeFreeRoad(25));
        assertEquals(2, game.getFreeRoadsRemaining());
        assertEquals(13, game.getRoadsRemaining(PlayerColor.WHITE));
    }

    @Test
    public void PlaceFreeRoad_NoCardActive_Throws() {
        GameSession game = new DevelopmentGame(DevCardType.ROAD_BUILDING).game();
        assertThrows(IllegalStateException.class, () -> game.placeFreeRoad(24));
        assertEquals(0, game.getFreeRoadsRemaining());
    }

}
