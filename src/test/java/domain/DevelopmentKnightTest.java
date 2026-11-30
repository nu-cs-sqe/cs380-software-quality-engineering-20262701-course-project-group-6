package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class DevelopmentKnightTest {
    @Test
    public void PlayKnight_OldAndNewCopySameTurn_UsesOldCopyAndMaturesNewNextTurn() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT, DevCardType.KNIGHT);
        fixture.buyAndMature();
        fixture.fundPurchase();
        fixture.roll(2);
        GameSession game = fixture.game();
        game.buyDevelopmentCard();
        assertEquals(2, game.getDevCardCount(PlayerColor.WHITE, DevCardType.KNIGHT));
        assertEquals(1, game.getPlayableDevCardCount(DevCardType.KNIGHT));
        game.playKnight();
        game.moveRobber(4);
        assertEquals(1, game.getDevCardCount(PlayerColor.WHITE, DevCardType.KNIGHT));
        assertThrows(IllegalStateException.class, game::playKnight);
        game.endTurn();
        fixture.turn(2);
        fixture.turn(2);
        assertEquals(1, game.getPlayableDevCardCount(DevCardType.KNIGHT));
        game.playKnight();
        assertEquals(2, game.getKnightsPlayed(PlayerColor.WHITE));
    }

    @Test
    public void PlayKnight_TwoOldCards_SecondWaitsUntilNextTurn() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT, DevCardType.KNIGHT);
        fixture.buyAndMature();
        fixture.fundPurchase();
        fixture.roll(2);
        fixture.game().buyDevelopmentCard();
        fixture.game().endTurn();
        fixture.turn(2);
        fixture.turn(2);
        GameSession game = fixture.game();
        assertEquals(2, game.getPlayableDevCardCount(DevCardType.KNIGHT));
        game.playKnight();
        game.moveRobber(4);
        assertThrows(IllegalStateException.class, game::playKnight);
        assertEquals(1, game.getDevCardCount(PlayerColor.WHITE, DevCardType.KNIGHT));
        fixture.roll(2);
        game.endTurn();
        fixture.turn(2);
        fixture.turn(2);
        game.playKnight();
        assertEquals(2, game.getKnightsPlayed(PlayerColor.WHITE));
    }

    @Test
    public void PlayKnight_NewlyBought_ThrowsWithoutConsumingCard() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        fixture.fundPurchase();
        fixture.roll(2);
        GameSession game = fixture.game();
        game.buyDevelopmentCard();
        assertThrows(IllegalStateException.class, game::playKnight);
        assertEquals(1, game.getDevCardCount(PlayerColor.WHITE, DevCardType.KNIGHT));
        assertEquals(0, game.getKnightsPlayed(PlayerColor.WHITE));
        assertEquals(RobberStep.NONE, game.getRobberStep());
    }

    @Test
    public void PlayKnight_NoCard_ThrowsWithoutStartingRobber() {
        GameSession game = new DevelopmentGame(DevCardType.KNIGHT).game();
        assertThrows(IllegalStateException.class, game::playKnight);
        assertEquals(RobberStep.NONE, game.getRobberStep());
    }

    @Test
    public void PlayKnight_RobberPending_ThrowsAndKeepsKnight() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        fixture.buyAndMature();
        fixture.roll(7);
        GameSession game = fixture.game();
        assertThrows(IllegalStateException.class, game::playKnight);
        assertThrows(IllegalStateException.class, game::buyDevelopmentCard);
        assertEquals(1, game.getDevCardCount(PlayerColor.WHITE, DevCardType.KNIGHT));
        assertEquals(0, game.getKnightsPlayed(PlayerColor.WHITE));
    }

    @Test
    public void PlayKnight_ColorPickingIncomplete_ThrowsIllegalStateException() {
        GameSession game = new GameSession(3, new java.util.Random(0));
        assertThrows(IllegalStateException.class, game::playKnight);
    }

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

    @Test
    public void RollDice_KnightAwaitingMove_ThrowsWithoutRolling() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        fixture.buyAndMature();
        fixture.game().playKnight();
        assertThrows(IllegalStateException.class, () -> fixture.roll(2));
        assertFalse(fixture.game().hasRolledThisTurn());
        fixture.game().moveRobber(4);
        fixture.roll(2);
        fixture.game().endTurn();
        assertEquals(PlayerColor.BLUE, fixture.game().getCurrentColor());
    }
}
