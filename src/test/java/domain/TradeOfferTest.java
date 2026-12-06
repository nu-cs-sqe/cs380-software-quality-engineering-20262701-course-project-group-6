package domain;

import org.junit.jupiter.api.Test;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TradeOfferTest {
    @Test
    void Constructor_OneCardOnEachSide_PreservesPlayersAndTerms() {
        TradeOffer offer = offer(Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));

        assertEquals(PlayerColor.WHITE, offer.getOfferingPlayer());
        assertEquals(PlayerColor.BLUE, offer.getTradingPartner());
        assertEquals(Map.of(ResourceCardType.BRICK, 1), offer.getOfferedResources());
        assertEquals(Map.of(ResourceCardType.LUMBER, 1), offer.getRequestedResources());
    }

    private static TradeOffer offer(Map<ResourceCardType, Integer> give, Map<ResourceCardType, Integer> receive) {
        return new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE, give, receive);
    }
}
