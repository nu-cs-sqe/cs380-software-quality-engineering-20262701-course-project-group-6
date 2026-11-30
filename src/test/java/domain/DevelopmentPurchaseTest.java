package domain;

import org.junit.jupiter.api.Test;
import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class DevelopmentPurchaseTest {
    @Test
    public void DevelopmentQueries_InvalidTypeOrColor_ThrowsIllegalArgumentException() {
        GameSession game = new DevelopmentGame(DevCardType.KNIGHT).game();
        assertThrows(IllegalArgumentException.class, () -> game.getDevCardCount(PlayerColor.WHITE, null));
        assertThrows(IllegalArgumentException.class, () -> game.getPlayableDevCardCount(null));
        assertThrows(IllegalArgumentException.class, () -> game.getDevCardCount(null, DevCardType.KNIGHT));
        assertThrows(IllegalArgumentException.class, () -> game.getDevCardCount(PlayerColor.RED, DevCardType.KNIGHT));
        assertThrows(IllegalArgumentException.class, () -> game.getKnightsPlayed(PlayerColor.RED));
        assertThrows(IllegalArgumentException.class, () -> game.getPublicVictoryPointCount(PlayerColor.RED));
    }

    @Test
    public void BuyDevelopmentCard_EmptyDeck_ThrowsWithoutPaying() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        GameSession game = fixture.game();
        int[] production = {8, 5, 12, 3, 4, 2};
        for (int turn = 0; turn < 90 && game.getDevelopmentCardsRemaining() > 0; turn++) {
            fixture.roll(production[turn % production.length]);
            if (canAfford(game)) {
                game.buyDevelopmentCard();
            }
            game.endTurn();
        }
        assertEquals(0, game.getDevelopmentCardsRemaining());
        prepareAffordableTurn(fixture, production);
        Map<ResourceCardType, Integer> hand = hand(game);
        Map<ResourceCardType, Integer> bank = bank(game);
        Map<DevCardType, Integer> cards = developmentCards(game);

        assertThrows(IllegalStateException.class, game::buyDevelopmentCard);

        assertEquals(hand, hand(game));
        assertEquals(bank, bank(game));
        assertEquals(cards, developmentCards(game));
        assertEquals(0, game.getDevelopmentCardsRemaining());
    }

    @Test
    public void BuyDevelopmentCard_ExactCost_PaysBankAndReceivesTopCard() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        preparePurchase(fixture, 8, 5, 2);
        GameSession game = fixture.game();
        assertPurchaseCost(game, 1, 1, 1);

        assertDevelopmentPurchase(game);

        assertPurchaseCost(game, 0, 0, 0);
    }

    @Test
    public void BuyDevelopmentCard_BeforeRolling_ThrowsAndKeepsDeck() {
        GameSession game = new DevelopmentGame(DevCardType.KNIGHT).game();
        assertFalse(game.hasRolledThisTurn());
        IllegalStateException error = assertThrows(IllegalStateException.class, game::buyDevelopmentCard);
        assertEquals("WHITE must roll before buying a development card", error.getMessage());
        assertEquals(25, game.getDevelopmentCardsRemaining());
    }

    @Test
    public void BuyDevelopmentCard_MissingOre_ThrowsAndChangesNothing() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        preparePurchase(fixture, 2, 5, 2);
        GameSession game = fixture.game();
        assertPurchaseCost(game, 0, 1, 1);

        assertRejectedPurchase(game);
    }

    @Test
    public void BuyDevelopmentCard_MissingWool_ThrowsAndChangesNothing() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        preparePurchase(fixture, 8, 2, 2);
        GameSession game = fixture.game();
        assertPurchaseCost(game, 1, 0, 1);

        assertRejectedPurchase(game);
    }

    @Test
    public void BuyDevelopmentCard_MissingGrain_ThrowsAndChangesNothing() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        preparePurchase(fixture, 8, 5, 2);
        GameSession game = fixture.game();
        game.buyDevelopmentCard();
        game.endTurn();
        fixture.turn(8);
        fixture.turn(5);
        fixture.roll(2);
        assertPurchaseCost(game, 1, 1, 0);

        assertRejectedPurchase(game);
    }

    @Test
    public void BuyDevelopmentCard_OneExtraOre_KeepsTheExtraOre() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        preparePurchase(fixture, 8, 8, 5);
        GameSession game = fixture.game();
        assertPurchaseCost(game, 2, 1, 1);

        assertDevelopmentPurchase(game);

        assertPurchaseCost(game, 1, 0, 0);
    }

    @Test
    public void BuyDevelopmentCard_OneExtraWool_KeepsTheExtraWool() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        preparePurchase(fixture, 5, 5, 8);
        GameSession game = fixture.game();
        assertPurchaseCost(game, 1, 2, 1);

        assertDevelopmentPurchase(game);

        assertPurchaseCost(game, 0, 1, 0);
    }

    @Test
    public void BuyDevelopmentCard_OneExtraGrain_KeepsTheExtraGrain() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        preparePurchase(fixture, 8, 5, 12);
        GameSession game = fixture.game();
        assertPurchaseCost(game, 1, 1, 2);

        assertDevelopmentPurchase(game);

        assertPurchaseCost(game, 0, 0, 1);
    }

    @Test
    public void EndTurn_BoughtCard_MaturesOnNextTurn() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.KNIGHT);
        fixture.buyAndMature();
        assertFalse(fixture.game().hasRolledThisTurn());
        assertEquals(1, fixture.game().getPlayableDevCardCount(DevCardType.KNIGHT));
    }

    @Test
    public void BuyDevelopmentCard_VictoryPoint_CountsImmediately() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.VICTORY_POINT);
        fixture.fundPurchase();
        fixture.roll(2);
        fixture.game().buyDevelopmentCard();
        assertEquals(3, fixture.game().getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(2, fixture.game().getPublicVictoryPointCount(PlayerColor.WHITE));
        assertEquals(0, fixture.game().getPlayableDevCardCount(DevCardType.VICTORY_POINT));
    }

    private static void preparePurchase(DevelopmentGame fixture, int... totals) {
        for (int total : totals) {
            fixture.turn(total);
        }
        fixture.roll(2);
    }

    private static void assertPurchaseCost(GameSession game, int ore, int wool, int grain) {
        assertEquals(ore, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
        assertEquals(wool, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.WOOL));
        assertEquals(grain, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.GRAIN));
    }

    private static void assertRejectedPurchase(GameSession game) {
        Map<ResourceCardType, Integer> held = hand(game);
        Map<ResourceCardType, Integer> supply = bank(game);
        Map<DevCardType, Integer> cards = developmentCards(game);
        int remaining = game.getDevelopmentCardsRemaining();
        assertTrue(game.hasRolledThisTurn());

        IllegalStateException error = assertThrows(IllegalStateException.class, game::buyDevelopmentCard);

        assertEquals("WHITE cannot afford a development card", error.getMessage());
        assertEquals(held, hand(game));
        assertEquals(supply, bank(game));
        assertEquals(cards, developmentCards(game));
        assertEquals(remaining, game.getDevelopmentCardsRemaining());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertTrue(game.hasRolledThisTurn());
    }

    private static void assertDevelopmentPurchase(GameSession game) {
        Map<ResourceCardType, Integer> held = hand(game);
        Map<ResourceCardType, Integer> supply = bank(game);
        Map<DevCardType, Integer> expectedCards = new EnumMap<>(developmentCards(game));
        expectedCards.merge(DevCardType.KNIGHT, 1, Integer::sum);
        int remaining = game.getDevelopmentCardsRemaining();
        Map<ResourceCardType, Integer> cost = Map.of(ResourceCardType.ORE, 1,
                ResourceCardType.WOOL, 1, ResourceCardType.GRAIN, 1);

        assertEquals(DevCardType.KNIGHT, game.buyDevelopmentCard());

        for (ResourceCardType type : ResourceCardType.values()) {
            int paid = cost.getOrDefault(type, 0);
            assertEquals(held.get(type) - paid, game.getResourceCount(PlayerColor.WHITE, type));
            assertEquals(supply.get(type) + paid, game.getBankResourceCount(type));
        }
        assertEquals(remaining - 1, game.getDevelopmentCardsRemaining());
        assertEquals(expectedCards, developmentCards(game));
        assertEquals(0, game.getPlayableDevCardCount(DevCardType.KNIGHT));
    }

    private static boolean canAfford(GameSession game) {
        PlayerColor color = game.getCurrentColor();
        return game.getResourceCount(color, ResourceCardType.ORE) > 0
                && game.getResourceCount(color, ResourceCardType.WOOL) > 0
                && game.getResourceCount(color, ResourceCardType.GRAIN) > 0;
    }

    private static void prepareAffordableTurn(DevelopmentGame fixture, int[] production) {
        for (int turn = 0; turn < 12; turn++) {
            fixture.roll(production[turn % production.length]);
            if (canAfford(fixture.game())) {
                return;
            }
            fixture.game().endTurn();
        }
        throw new AssertionError("Production must supply another purchase cost");
    }

    private static Map<ResourceCardType, Integer> hand(GameSession game) {
        Map<ResourceCardType, Integer> counts = new EnumMap<>(ResourceCardType.class);
        for (ResourceCardType type : ResourceCardType.values()) {
            counts.put(type, game.getResourceCount(game.getCurrentColor(), type));
        }
        return counts;
    }

    private static Map<ResourceCardType, Integer> bank(GameSession game) {
        Map<ResourceCardType, Integer> counts = new EnumMap<>(ResourceCardType.class);
        for (ResourceCardType type : ResourceCardType.values()) {
            counts.put(type, game.getBankResourceCount(type));
        }
        return counts;
    }

    private static Map<DevCardType, Integer> developmentCards(GameSession game) {
        Map<DevCardType, Integer> counts = new EnumMap<>(DevCardType.class);
        for (DevCardType type : DevCardType.values()) {
            counts.put(type, game.getDevCardCount(game.getCurrentColor(), type));
        }
        return counts;
    }
}
