package domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ManualPlayerTest {
    @ParameterizedTest
    @EnumSource(PlayerColor.class)
    void ForManualSetup_ValidColor_StartsWithFullSuppliesAndNoCards(PlayerColor color) {
        Player player = Player.forManualSetup(color);

        assertEquals(color, player.getColor());
        assertEquals(5, player.getSettlementsRemaining());
        assertEquals(4, player.getCitiesRemaining());
        assertEquals(15, player.getRoadsRemaining());
        assertEquals(0, player.getVictoryPointCount());
        assertEquals(0, player.getTotalResourceCount());
        for (DevCardType type : DevCardType.values()) {
            assertEquals(0, player.getDevCardCount(type));
        }
    }
}
