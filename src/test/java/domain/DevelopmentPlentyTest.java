package domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class DevelopmentPlentyTest {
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

}
