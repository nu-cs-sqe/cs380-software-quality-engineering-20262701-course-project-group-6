package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class DevelopmentPlentyTest {
    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    public void PlayYearOfPlenty_ExactBankSupply_EmptiesChosenPile(int bankBrick) {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.YEAR_OF_PLENTY);
        fixture.buyAndMature();
        int available = fixture.game().getBankResourceCount(ResourceCardType.BRICK);
        for (int turn = 0; turn < 18; turn++) {
            fixture.turn(turn < available - bankBrick ? 6 : 2);
        }
        GameSession game = fixture.game();
        ResourceCardType second = bankBrick == 2 ? ResourceCardType.BRICK : ResourceCardType.ORE;
        game.playYearOfPlenty(ResourceCardType.BRICK, second);
        assertEquals(0, game.getBankResourceCount(ResourceCardType.BRICK));
        assertEquals(0, game.getDevCardCount(PlayerColor.WHITE, DevCardType.YEAR_OF_PLENTY));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    public void PlayYearOfPlenty_FewerThanTwoOfSameType_ThrowsAndAllowsRetry(int bankBrick) {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.YEAR_OF_PLENTY);
        fixture.buyAndMature();
        int available = fixture.game().getBankResourceCount(ResourceCardType.BRICK);
        for (int turn = 0; turn < 18; turn++) {
            fixture.turn(turn < available - bankBrick ? 6 : 2);
        }
        GameSession game = fixture.game();
        int brick = game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK);
        assertEquals(bankBrick, game.getBankResourceCount(ResourceCardType.BRICK));

        assertThrows(IllegalStateException.class,
                () -> game.playYearOfPlenty(ResourceCardType.BRICK, ResourceCardType.BRICK));

        assertEquals(brick, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(bankBrick, game.getBankResourceCount(ResourceCardType.BRICK));
        assertEquals(1, game.getDevCardCount(PlayerColor.WHITE, DevCardType.YEAR_OF_PLENTY));
        game.playYearOfPlenty(ResourceCardType.ORE, ResourceCardType.ORE);
        assertEquals(2, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
    }

    @Test
    public void PlayYearOfPlenty_SecondTypeUnavailable_DoesNotPayFirstType() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.YEAR_OF_PLENTY);
        fixture.buyAndMature();
        for (int turn = 0; turn < 18; turn++) {
            fixture.turn(6);
        }
        GameSession game = fixture.game();
        assertThrows(IllegalStateException.class,
                () -> game.playYearOfPlenty(ResourceCardType.WOOL, ResourceCardType.BRICK));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.WOOL));
        assertEquals(1, game.getDevCardCount(PlayerColor.WHITE, DevCardType.YEAR_OF_PLENTY));
    }

    @Test
    public void PlayYearOfPlenty_NullChoice_ThrowsAndKeepsCard() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.YEAR_OF_PLENTY);
        fixture.buyAndMature();
        GameSession game = fixture.game();
        assertThrows(IllegalArgumentException.class, () -> game.playYearOfPlenty(null, ResourceCardType.ORE));
        assertThrows(IllegalArgumentException.class, () -> game.playYearOfPlenty(ResourceCardType.ORE, null));
        assertEquals(1, game.getDevCardCount(PlayerColor.WHITE, DevCardType.YEAR_OF_PLENTY));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    public void PlayYearOfPlenty_TwoAvailableResources_TransfersAndConsumesCard(boolean sameType) {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.YEAR_OF_PLENTY);
        fixture.buyAndMature();
        GameSession game = fixture.game();
        ResourceCardType second = sameType ? ResourceCardType.ORE : ResourceCardType.WOOL;
        int ore = game.getBankResourceCount(ResourceCardType.ORE);
        int wool = game.getBankResourceCount(ResourceCardType.WOOL);

        game.playYearOfPlenty(ResourceCardType.ORE, second);

        assertEquals(sameType ? 2 : 1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
        assertEquals(sameType ? 0 : 1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.WOOL));
        assertEquals(ore - (sameType ? 2 : 1), game.getBankResourceCount(ResourceCardType.ORE));
        assertEquals(wool - (sameType ? 0 : 1), game.getBankResourceCount(ResourceCardType.WOOL));
        assertEquals(0, game.getDevCardCount(PlayerColor.WHITE, DevCardType.YEAR_OF_PLENTY));
        assertEquals(24, game.getDevelopmentCardsRemaining());
        assertEquals(0, game.getPlayableDevCardCount(DevCardType.YEAR_OF_PLENTY));
    }

    @Test
    public void PlayYearOfPlenty_SecondCardThisTurn_ThrowsAndTransfersNothing() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.YEAR_OF_PLENTY);
        fixture.buyAndMature();
        GameSession game = fixture.game();
        game.playYearOfPlenty(ResourceCardType.ORE, ResourceCardType.ORE);
        assertThrows(IllegalStateException.class,
                () -> game.playYearOfPlenty(ResourceCardType.WOOL, ResourceCardType.WOOL));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.WOOL));
    }
}
