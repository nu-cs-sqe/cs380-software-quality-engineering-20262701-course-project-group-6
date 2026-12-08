package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TradeOfferTest {
    @Test
    void Constructor_OneCardOnEachSide_PreservesPlayersAndTerms() {
        TradeOffer offer = offer(Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));

        assertEquals(PlayerColor.WHITE, offer.getOfferingPlayer());
        assertEquals(PlayerColor.BLUE, offer.getTradingPartner());
        assertEquals(Map.of(ResourceCardType.BRICK, 1), offer.getOfferedResources());
        assertEquals(Map.of(ResourceCardType.LUMBER, 1), offer.getRequestedResources());
    }

    @Test
    void Constructor_MultipleTypesAndUnequalRatio_PreservesWholeOffer() {
        Map<ResourceCardType, Integer> give = Map.of(ResourceCardType.BRICK, 2, ResourceCardType.WOOL, 1);
        Map<ResourceCardType, Integer> receive = Map.of(ResourceCardType.LUMBER, 1, ResourceCardType.GRAIN, 1);

        TradeOffer offer = offer(give, receive);

        assertEquals(give, offer.getOfferedResources());
        assertEquals(receive, offer.getRequestedResources());
    }

    @Test
    void Constructor_NullOfferingPlayer_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new TradeOffer(null, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1)));
    }

    @Test
    void Constructor_NullTradingPartner_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new TradeOffer(PlayerColor.WHITE, null,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1)));
    }

    @Test
    void Constructor_SamePlayerOnBothSides_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new TradeOffer(PlayerColor.WHITE, PlayerColor.WHITE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1)));
    }

    @Test
    void Constructor_NullOfferedMap_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> offer(null, Map.of(ResourceCardType.LUMBER, 1)));
    }

    @Test
    void Constructor_NullRequestedMap_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> offer(Map.of(ResourceCardType.BRICK, 1), null));
    }

    @Test
    void Constructor_EmptyOfferedMap_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> offer(Map.of(), Map.of(ResourceCardType.LUMBER, 1)));
    }

    @Test
    void Constructor_EmptyRequestedMap_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> offer(Map.of(ResourceCardType.BRICK, 1), Map.of()));
    }

    @Test
    void Constructor_NullOfferedType_ThrowsIllegalArgumentException() {
        Map<ResourceCardType, Integer> terms = new HashMap<>();
        terms.put(null, 1);

        assertThrows(IllegalArgumentException.class, () -> offer(terms, Map.of(ResourceCardType.LUMBER, 1)));
    }

    @Test
    void Constructor_NullRequestedType_ThrowsIllegalArgumentException() {
        Map<ResourceCardType, Integer> terms = new HashMap<>();
        terms.put(null, 1);

        assertThrows(IllegalArgumentException.class, () -> offer(Map.of(ResourceCardType.BRICK, 1), terms));
    }

    @Test
    void Constructor_NullOfferedQuantity_ThrowsIllegalArgumentException() {
        Map<ResourceCardType, Integer> terms = new HashMap<>();
        terms.put(ResourceCardType.BRICK, null);

        assertThrows(IllegalArgumentException.class, () -> offer(terms, Map.of(ResourceCardType.LUMBER, 1)));
    }

    @Test
    void Constructor_NullRequestedQuantity_ThrowsIllegalArgumentException() {
        Map<ResourceCardType, Integer> terms = new HashMap<>();
        terms.put(ResourceCardType.LUMBER, null);

        assertThrows(IllegalArgumentException.class, () -> offer(Map.of(ResourceCardType.BRICK, 1), terms));
    }

    @Test
    void Constructor_ZeroOfferedQuantity_ThrowsIllegalArgumentException() {
        Map<ResourceCardType, Integer> terms = new HashMap<>();
        terms.put(ResourceCardType.BRICK, 0);

        assertThrows(IllegalArgumentException.class, () -> offer(terms, Map.of(ResourceCardType.LUMBER, 1)));
    }

    @Test
    void Constructor_ZeroRequestedQuantity_ThrowsIllegalArgumentException() {
        Map<ResourceCardType, Integer> terms = new HashMap<>();
        terms.put(ResourceCardType.LUMBER, 0);

        assertThrows(IllegalArgumentException.class, () -> offer(Map.of(ResourceCardType.BRICK, 1), terms));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void Constructor_NegativeOfferedQuantity_ThrowsIllegalArgumentException(int amount) {
        assertThrows(IllegalArgumentException.class,
                () -> offer(Map.of(ResourceCardType.BRICK, amount), Map.of(ResourceCardType.LUMBER, 1)));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, Integer.MIN_VALUE})
    void Constructor_NegativeRequestedQuantity_ThrowsIllegalArgumentException(int amount) {
        assertThrows(IllegalArgumentException.class,
                () -> offer(Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, amount)));
    }

    @Test
    void Constructor_MaximumIntegerQuantities_DoesNotOverflowOrSumTerms() {
        TradeOffer offer = offer(Map.of(ResourceCardType.BRICK, Integer.MAX_VALUE),
                Map.of(ResourceCardType.LUMBER, Integer.MAX_VALUE));

        assertEquals(Map.of(ResourceCardType.BRICK, Integer.MAX_VALUE), offer.getOfferedResources());
        assertEquals(Map.of(ResourceCardType.LUMBER, Integer.MAX_VALUE), offer.getRequestedResources());
    }

    @ParameterizedTest
    @EnumSource(ResourceCardType.class)
    void Constructor_ResourceOnBothSides_ThrowsIllegalArgumentException(ResourceCardType type) {
        assertThrows(IllegalArgumentException.class, () -> offer(Map.of(type, 1), Map.of(type, 1)));
    }

    @Test
    void ResourceQueries_CallerChangesMaps_OfferTermsRemainImmutable() {
        Map<ResourceCardType, Integer> give = new HashMap<>(Map.of(ResourceCardType.BRICK, 1));
        Map<ResourceCardType, Integer> receive = new HashMap<>(Map.of(ResourceCardType.LUMBER, 1));
        TradeOffer offer = offer(give, receive);

        give.clear();
        receive.put(ResourceCardType.LUMBER, 2);

        assertEquals(Map.of(ResourceCardType.BRICK, 1), offer.getOfferedResources());
        assertEquals(Map.of(ResourceCardType.LUMBER, 1), offer.getRequestedResources());
        assertThrows(UnsupportedOperationException.class, () -> offer.getOfferedResources().clear());
        assertThrows(UnsupportedOperationException.class, () -> offer.getRequestedResources().clear());
    }

    private static TradeOffer offer(Map<ResourceCardType, Integer> give, Map<ResourceCardType, Integer> receive) {
        return new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE, give, receive);
    }
}
