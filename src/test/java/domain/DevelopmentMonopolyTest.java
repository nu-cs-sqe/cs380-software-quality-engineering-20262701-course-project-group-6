package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class DevelopmentMonopolyTest {
    @ParameterizedTest
    @EnumSource(ResourceCardType.class)
    public void PlayMonopoly_EachType_TakesAllOpponentsCardsAndLeavesBank(ResourceCardType type) {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.MONOPOLY);
        fixture.buyAndMature();
        fixture.roll(2);
        GameSession game = fixture.game();
        int own = game.getResourceCount(PlayerColor.WHITE, type);
        int blue = game.getResourceCount(PlayerColor.BLUE, type);
        int orange = game.getResourceCount(PlayerColor.ORANGE, type);
        int bank = game.getBankResourceCount(type);

        game.playMonopoly(type);

        assertEquals(own + blue + orange, game.getResourceCount(PlayerColor.WHITE, type));
        assertEquals(0, game.getResourceCount(PlayerColor.BLUE, type));
        assertEquals(0, game.getResourceCount(PlayerColor.ORANGE, type));
        assertEquals(bank, game.getBankResourceCount(type));
        assertEquals(0, game.getDevCardCount(PlayerColor.WHITE, DevCardType.MONOPOLY));
        assertEquals(24, game.getDevelopmentCardsRemaining());
    }

    @Test
    public void PlayMonopoly_NullType_ThrowsAndKeepsCard() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.MONOPOLY);
        fixture.buyAndMature();
        assertThrows(IllegalArgumentException.class, () -> fixture.game().playMonopoly(null));
        assertEquals(1, fixture.game().getDevCardCount(PlayerColor.WHITE, DevCardType.MONOPOLY));
    }
}
