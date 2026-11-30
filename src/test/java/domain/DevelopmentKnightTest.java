package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class DevelopmentKnightTest {
    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    public void PlayKnight_BeforeOrAfterRoll_MovesRobberAndCountsArmy(boolean afterRoll) {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        fixture.buyAndMature();
        GameSession game = fixture.game();
        if (afterRoll) {
            fixture.roll(2);
        }
        game.playKnight();
        assertEquals(RobberStep.MOVE, game.getRobberStep());
        assertEquals(0, game.getDevCardCount(PlayerColor.WHITE, DevCardType.KNIGHT));
        assertEquals(1, game.getKnightsPlayed(PlayerColor.WHITE));
        assertEquals(24, game.getDevelopmentCardsRemaining());
        assertEquals(afterRoll, game.hasRolledThisTurn());
        game.moveRobber(2);
        assertEquals(RobberStep.STEAL, game.getRobberStep());
        game.steal(PlayerColor.ORANGE);
        assertEquals(RobberStep.NONE, game.getRobberStep());
        assertEquals(0, game.getPlayableDevCardCount(DevCardType.KNIGHT));
    }

    @Test
    public void PlayKnight_HandAboveSeven_DoesNotDiscard() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        fixture.buyAndMature();
        for (int turn = 0; turn < 6; turn++) {
            fixture.turn(6);
        }
        GameSession game = fixture.game();
        int brick = game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK);
        game.playKnight();
        assertEquals(RobberStep.MOVE, game.getRobberStep());
        assertEquals(0, game.getDiscardsOwed().size());
        assertEquals(brick, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
    }

}
