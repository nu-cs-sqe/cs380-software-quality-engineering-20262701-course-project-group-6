package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTradingTest {
    @Test
    void GetPendingTrade_NoOffer_ReturnsEmptyDuringSetupAndPlay() {
        GameSession setup = new GameSession(3, new Random(0));
        GameSession playing = TradingGame.ready();

        assertTrue(setup.getPendingTrade().isEmpty());
        assertTrue(playing.getPendingTrade().isEmpty());
    }

    @Test
    void OfferTrade_ValidTerms_RecordsOfferWithoutTransferringCards() {
        GameSession game = TradingGame.ready();
        List<Object> before = TradingGame.state(game);

        offer(game);

        TradeOffer pending = game.getPendingTrade().orElseThrow();
        assertEquals(PlayerColor.WHITE, pending.getOfferingPlayer());
        assertEquals(PlayerColor.BLUE, pending.getTradingPartner());
        assertEquals(Map.of(ResourceCardType.BRICK, 1), pending.getOfferedResources());
        assertEquals(Map.of(ResourceCardType.LUMBER, 1), pending.getRequestedResources());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_AnotherPickedPlayer_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.offerTrade(PlayerColor.BLUE, PlayerColor.ORANGE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1)));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_AbsentPartner_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.offerTrade(PlayerColor.WHITE, PlayerColor.RED,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1)));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_NullOfferingPlayer_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.offerTrade(null, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1)));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_NullPartner_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.offerTrade(PlayerColor.WHITE, null,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1)));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_SelfTrade_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.offerTrade(PlayerColor.WHITE, PlayerColor.WHITE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1)));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_OneMoreThanHeld_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        TradingGame.setResource(game, PlayerColor.WHITE, ResourceCardType.BRICK, 2);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 3), Map.of(ResourceCardType.LUMBER, 1)));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_ZeroCardsHeld_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        TradingGame.setResource(game, PlayerColor.WHITE, ResourceCardType.BRICK, 0);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1)));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_MaximumIntegerQuantity_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        TradingGame.setResource(game, PlayerColor.WHITE, ResourceCardType.BRICK, 2);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, Integer.MAX_VALUE), Map.of(ResourceCardType.LUMBER, 1)));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_ColorsNotPicked_RejectsWithoutMutation() {
        GameSession game = new GameSession(3, new Random(0));
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> offer(game));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @ParameterizedTest
    @EnumSource(value = SetupStep.class, names = {"SETTLEMENT", "ROAD"})
    void OfferTrade_ManualPlacementPending_RejectsWithoutMutation(SetupStep step) {
        GameSession game = TradingGame.manual();
        if (step == SetupStep.ROAD) {
            game.placeSetupSettlement(PlayerColor.WHITE, 0);
        }
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> offer(game));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_BeforeRolling_RejectsWithoutMutation() {
        GameSession game = TradingGame.picked();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> offer(game));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @ParameterizedTest
    @EnumSource(value = RobberStep.class, names = {"DISCARD", "MOVE", "STEAL"})
    void OfferTrade_RobberStepPending_RejectsWithoutMutation(RobberStep step) {
        GameSession game = TradingGame.robber(step);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> offer(game));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_FreeRoadsPending_RejectsWithoutMutation() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.ROAD_BUILDING);
        fixture.buyAndMature();
        fixture.roll(2);
        GameSession game = fixture.game();
        game.playRoadBuilding();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> offer(game));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_AfterWinnerDeclared_RejectsWithoutMutation() {
        GameSession game = TradingGame.won();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> offer(game));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_AnotherOfferPending_PreservesOriginalOffer() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer first = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> offer(game));

        assertSame(first, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void NormalActions_OfferPending_RejectWithoutChangingState() {
        for (Consumer<GameSession> action : normalActions()) {
            GameSession game = TradingGame.ready();
            offer(game);
            TradeOffer pending = game.getPendingTrade().orElseThrow();
            List<Object> before = TradingGame.state(game);

            assertThrows(IllegalStateException.class, () -> action.accept(game));

            assertSame(pending, game.getPendingTrade().orElseThrow());
            assertEquals(before, TradingGame.state(game));
        }
    }

    @Test
    void AcceptTrade_SelectedPartner_ExchangesExactlyOnceAndClosesOffer() {
        GameSession game = TradingGame.ready();
        offer(game);
        List<Object> outside = TradingGame.outsideTrade(game);

        game.acceptTrade(PlayerColor.BLUE, game.getPendingTrade().orElseThrow());

        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(1, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.BRICK));
        assertEquals(1, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.LUMBER));
        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(outside, TradingGame.outsideTrade(game));
    }

    @Test
    void AcceptTrade_MultipleTypesAtExactSupply_ExchangesWholeUnequalOffer() {
        GameSession game = TradingGame.ready();
        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 2, ResourceCardType.WOOL, 1),
                Map.of(ResourceCardType.LUMBER, 1, ResourceCardType.GRAIN, 1));
        List<Object> outside = TradingGame.outsideTrade(game);

        game.acceptTrade(PlayerColor.BLUE, game.getPendingTrade().orElseThrow());

        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.WOOL));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.GRAIN));
        assertEquals(2, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.BRICK));
        assertEquals(1, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.WOOL));
        assertEquals(1, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.LUMBER));
        assertEquals(0, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.GRAIN));
        assertEquals(outside, TradingGame.outsideTrade(game));
    }

    @ParameterizedTest
    @EnumSource(value = PlayerColor.class, names = {"WHITE", "ORANGE"})
    void AcceptTrade_ActorIsNotSelectedPartner_RejectsWithoutMutation(PlayerColor actor) {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(actor, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_NullResponder_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.acceptTrade(null, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_NullOffer_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.acceptTrade(PlayerColor.BLUE, null));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_NoPendingOffer_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        TradeOffer unsubmitted = new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, unsubmitted));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_AlreadyAccepted_RejectsSecondExchange() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer accepted = game.getPendingTrade().orElseThrow();
        game.acceptTrade(PlayerColor.BLUE, accepted);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, accepted));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_IdenticalButUnsubmittedOffer_RequiresExactPendingOffer() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        TradeOffer other = new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE,
                pending.getOfferedResources(), pending.getRequestedResources());
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, other));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_OfferingHandNoLongerAffordable_RevalidatesBeforeAnyTransfer() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        TradingGame.setResource(game, PlayerColor.WHITE, ResourceCardType.BRICK, 0);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_PartnerOneCardShort_RejectsWithoutPartialExchange() {
        GameSession game = TradingGame.ready();
        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 3));
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_LaterResourceUnavailable_RejectsEntireMultiResourceExchange() {
        GameSession game = TradingGame.ready();
        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1, ResourceCardType.WOOL, 1),
                Map.of(ResourceCardType.LUMBER, 1, ResourceCardType.GRAIN, 1));
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        TradingGame.setResource(game, PlayerColor.BLUE, ResourceCardType.GRAIN, 0);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void DeclineTrade_AuthorizedPlayer_ClosesWithoutTransferringCards() {
        GameSession game = TradingGame.ready();
        offer(game);
        List<Object> before = TradingGame.state(game);

        game.declineTrade(PlayerColor.BLUE, game.getPendingTrade().orElseThrow());

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void DeclineTrade_UnauthorizedPlayer_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.declineTrade(PlayerColor.WHITE, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void DeclineTrade_NullActor_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.declineTrade(null, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void DeclineTrade_NullOffer_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.declineTrade(PlayerColor.BLUE, null));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void DeclineTrade_AlreadyClosed_RejectsRepeatedResponse() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer closed = game.getPendingTrade().orElseThrow();
        game.declineTrade(PlayerColor.BLUE, closed);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.declineTrade(PlayerColor.BLUE, closed));
        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, closed));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void CancelTrade_AuthorizedPlayer_ClosesWithoutTransferringCards() {
        GameSession game = TradingGame.ready();
        offer(game);
        List<Object> before = TradingGame.state(game);

        game.cancelTrade(PlayerColor.WHITE, game.getPendingTrade().orElseThrow());

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void CancelTrade_UnauthorizedPlayer_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.cancelTrade(PlayerColor.BLUE, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void CancelTrade_NullActor_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.cancelTrade(null, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void CancelTrade_NullOffer_RejectsWithoutMutation() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.cancelTrade(PlayerColor.WHITE, null));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void CancelTrade_AlreadyClosed_RejectsRepeatedResponse() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer closed = game.getPendingTrade().orElseThrow();
        game.cancelTrade(PlayerColor.WHITE, closed);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.cancelTrade(PlayerColor.WHITE, closed));
        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, closed));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void OfferTrade_CancelThenRevise_RequiresFreshPartnerAcceptance() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer old = game.getPendingTrade().orElseThrow();
        game.cancelTrade(PlayerColor.WHITE, old);
        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 2), Map.of(ResourceCardType.LUMBER, 1));
        TradeOffer revised = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, old));
        assertSame(revised, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
        game.acceptTrade(PlayerColor.BLUE, revised);
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(2, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.BRICK));
    }

    @Test
    void Trade_BetweenBuildAndPurchase_ContinuesSameTurnAndAllowsAnotherTrade() {
        GameSession game = TradingGame.ready();
        TradingGame.setResource(game, PlayerColor.WHITE, ResourceCardType.BRICK, 3);
        TradingGame.setResource(game, PlayerColor.WHITE, ResourceCardType.ORE, 1);
        offer(game);
        game.acceptTrade(PlayerColor.BLUE, game.getPendingTrade().orElseThrow());
        game.buildRoad(game.getBoard().getRoadSpots(PlayerColor.WHITE).iterator().next());

        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.GRAIN, 1));
        game.acceptTrade(PlayerColor.BLUE, game.getPendingTrade().orElseThrow());
        game.buyDevelopmentCard();

        assertEquals(12, game.getRoadsRemaining(PlayerColor.WHITE));
        assertEquals(24, game.getDevelopmentCardsRemaining());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertTrue(game.hasRolledThisTurn());
        game.endTurn();
        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
    }

    @Test
    void OfferTrade_ZeroQuantity_RejectsTermsWithoutCreatingOffer() {
        GameSession game = TradingGame.ready();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalArgumentException.class, () -> game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 0), Map.of(ResourceCardType.LUMBER, 1)));

        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_PartnerHasZeroCards_RejectsWithoutPartialExchange() {
        GameSession game = TradingGame.ready();
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        TradingGame.setResource(game, PlayerColor.BLUE, ResourceCardType.LUMBER, 0);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, pending));
        assertEquals(before, TradingGame.state(game));
        game.cancelTrade(PlayerColor.WHITE, pending);
        assertTrue(game.getPendingTrade().isEmpty());
    }

    @Test
    void AcceptTrade_MaximumRequestedQuantity_RejectsWithoutOverflow() {
        GameSession game = TradingGame.ready();
        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, Integer.MAX_VALUE));
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void Trade_FourPlayerGame_CanTradeWithRed() {
        GameSession game = TradingGame.fourPlayers();
        game.offerTrade(PlayerColor.WHITE, PlayerColor.RED,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.GRAIN, 1));

        game.acceptTrade(PlayerColor.RED, game.getPendingTrade().orElseThrow());

        assertEquals(1, game.getResourceCount(PlayerColor.RED, ResourceCardType.BRICK));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.GRAIN));
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertTrue(game.getPendingTrade().isEmpty());
    }

    @Test
    void AcceptTrade_ColorsNotPicked_RejectsIneligibleTurnWithoutMutation() {
        GameSession game = new GameSession(3, new Random(0));
        TradeOffer previous = new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));
        List<Object> before = TradingGame.state(game);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> game.acceptTrade(PlayerColor.BLUE, previous));

        assertEquals("Players are still picking colors", error.getMessage());
        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_ManualSetup_RejectsIneligibleTurnWithoutMutation() {
        GameSession game = TradingGame.manual();
        TradeOffer previous = new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));
        List<Object> before = TradingGame.state(game);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> game.acceptTrade(PlayerColor.BLUE, previous));

        assertEquals("Finish manual setup before playing", error.getMessage());
        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_BeforeRolling_RejectsIneligibleTurnWithoutMutation() {
        GameSession game = TradingGame.picked();
        TradeOffer previous = new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));
        List<Object> before = TradingGame.state(game);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> game.acceptTrade(PlayerColor.BLUE, previous));

        assertEquals("WHITE must roll before accepting a trade", error.getMessage());
        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_RobberPending_RejectsIneligibleTurnWithoutMutation() {
        GameSession game = TradingGame.robber(RobberStep.MOVE);
        TradeOffer previous = new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));
        List<Object> before = TradingGame.state(game);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> game.acceptTrade(PlayerColor.BLUE, previous));

        assertEquals("WHITE must finish with the robber before accepting a trade", error.getMessage());
        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_FreeRoadsPending_RejectsIneligibleTurnWithoutMutation() {
        GameSession game = freeRoadGame();
        TradeOffer previous = new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));
        List<Object> before = TradingGame.state(game);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> game.acceptTrade(PlayerColor.BLUE, previous));

        assertEquals("WHITE must place the free roads before accepting a trade", error.getMessage());
        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @Test
    void AcceptTrade_AfterWinner_RejectsIneligibleTurnWithoutMutation() {
        GameSession game = TradingGame.won();
        TradeOffer previous = new TradeOffer(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));
        List<Object> before = TradingGame.state(game);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> game.acceptTrade(PlayerColor.BLUE, previous));

        assertEquals("Game is over; WHITE has already won", error.getMessage());
        assertTrue(game.getPendingTrade().isEmpty());
        assertEquals(before, TradingGame.state(game));
    }

    @ParameterizedTest
    @EnumSource(value = ResourceCardType.class, names = {"BRICK", "WOOL"})
    void AcceptTrade_OneOfferedTypeDepleted_RejectsWholeExchange(ResourceCardType depleted) {
        GameSession game = TradingGame.ready();
        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1, ResourceCardType.WOOL, 1), Map.of(ResourceCardType.LUMBER, 1));
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        TradingGame.setResource(game, PlayerColor.WHITE, depleted, 0);
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(PlayerColor.BLUE, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    @ParameterizedTest
    @EnumSource(value = PlayerColor.class, names = {"WHITE", "ORANGE"})
    void AcceptTrade_UnauthorizedPlayerCanAffordExchange_StillRejects(PlayerColor actor) {
        GameSession game = TradingGame.ready();
        TradingGame.setResource(game, actor, ResourceCardType.LUMBER, 1);
        offer(game);
        TradeOffer pending = game.getPendingTrade().orElseThrow();
        List<Object> before = TradingGame.state(game);

        assertThrows(IllegalStateException.class, () -> game.acceptTrade(actor, pending));

        assertSame(pending, game.getPendingTrade().orElseThrow());
        assertEquals(before, TradingGame.state(game));
    }

    private static List<Consumer<GameSession>> normalActions() {
        return List.of(GameSession::rollDice, GameSession::endTurn, GameSession::buyDevelopmentCard,
                GameSession::playKnight, GameSession::playRoadBuilding,
                game -> game.placeFreeRoad(0), game -> game.buildRoad(0),
                game -> game.buildSettlement(0), game -> game.buildCity(0),
                game -> game.playYearOfPlenty(ResourceCardType.BRICK, ResourceCardType.LUMBER),
                game -> game.playMonopoly(ResourceCardType.WOOL),
                game -> game.discard(PlayerColor.WHITE, Map.of(ResourceCardType.BRICK, 1)),
                game -> game.moveRobber(0), game -> game.steal(PlayerColor.BLUE));
    }

    private static GameSession freeRoadGame() {
        DevelopmentGame fixture = new DevelopmentGame(DevCardType.ROAD_BUILDING);
        fixture.buyAndMature();
        fixture.roll(2);
        GameSession game = fixture.game();
        game.playRoadBuilding();
        return game;
    }

    private static void offer(GameSession game) {
        game.offerTrade(PlayerColor.WHITE, PlayerColor.BLUE,
                Map.of(ResourceCardType.BRICK, 1), Map.of(ResourceCardType.LUMBER, 1));
    }
}
