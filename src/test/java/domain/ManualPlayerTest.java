package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

    @Test
    void ForManualSetup_NullColor_ThrowsIllegalArgumentException() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Player.forManualSetup(null));

        assertEquals("Player color is required", error.getMessage());
    }

    @Test
    void PlaceStartingPieces_ZeroOneTwoPairs_UsesPiecesAndEarnsPoints() {
        Player player = Player.forManualSetup(PlayerColor.WHITE);

        for (int pairs = 1; pairs <= 2; pairs++) {
            player.placeSettlementPiece();
            player.placeRoadPiece();

            assertEquals(5 - pairs, player.getSettlementsRemaining());
            assertEquals(15 - pairs, player.getRoadsRemaining());
            assertEquals(pairs, player.getVictoryPointCount());
        }
    }

    @Test
    void PlaceCityPiece_NoStartingSettlement_ThrowsWithoutUsingPieces() {
        Player player = Player.forManualSetup(PlayerColor.WHITE);

        assertThrows(IllegalStateException.class, player::placeCityPiece);

        assertEquals(5, player.getSettlementsRemaining());
        assertEquals(4, player.getCitiesRemaining());
        assertEquals(0, player.getVictoryPointCount());
    }
}
