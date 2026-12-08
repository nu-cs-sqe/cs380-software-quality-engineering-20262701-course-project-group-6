package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;

public class GameSessionTest {

    @Test
    public void Constructor_FourPlayers_AllColorsAvailableAndFullBank() {
        GameSession game = new GameSession(4, new Random());

        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.ORANGE, PlayerColor.WHITE, PlayerColor.RED),
                game.getAvailableColors());
        for (ResourceCardType type : ResourceCardType.values()) {
            assertEquals(19, game.getBankResourceCount(type));
        }
    }

    @Test
    public void Constructor_TwoPlayers_ThrowsIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameSession(2, new Random()));

        assertEquals("A game needs 3 or 4 players (was 2)", exception.getMessage());
    }

    @Test
    public void Constructor_ThreePlayers_RedNotAvailable() {
        GameSession game = new GameSession(3, new Random());

        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.ORANGE, PlayerColor.WHITE), game.getAvailableColors());
    }

    @Test
    public void Constructor_FivePlayers_ThrowsIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameSession(5, new Random()));

        assertEquals("A game needs 3 or 4 players (was 5)", exception.getMessage());
    }

    @Test
    public void Constructor_NullRandom_ThrowsIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameSession(4, null));

        assertEquals("Random is required to start a game", exception.getMessage());
    }

    @Test
    public void RollForStartingOrder_FourPlayers_EachSeatOnce() {
        GameSession game = new GameSession(4, new Random());

        List<Integer> order = game.rollForStartingOrder();

        assertEquals(Set.of(1, 2, 3, 4), Set.copyOf(order));
        assertEquals(4, order.size());
    }

    @Test
    public void RollForStartingOrder_AlreadyRolled_ThrowsIllegalStateException() {
        GameSession game = new GameSession(4, new Random());
        game.rollForStartingOrder();

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::rollForStartingOrder);

        assertEquals("The starting order was already rolled", exception.getMessage());
    }

    @Test
    public void GetSeatToPick_RolledNobodyPicked_FirstSeatInOrder() {
        GameSession game = new GameSession(4, new Random());
        List<Integer> order = game.rollForStartingOrder();

        int seat = game.getSeatToPick();

        assertEquals(order.get(0), seat);
    }

    @Test
    public void GetSeatToPick_NotRolledYet_ThrowsIllegalStateException() {
        GameSession game = new GameSession(4, new Random());

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::getSeatToPick);

        assertEquals("Players are not picking colors", exception.getMessage());
    }

    @Test
    public void GetTurnOrder_RolledNobodyPicked_Empty() {
        GameSession game = new GameSession(4, new Random());
        game.rollForStartingOrder();

        List<PlayerColor> turnOrder = game.getTurnOrder();

        assertEquals(List.of(), turnOrder);
    }

    @Test
    public void GetAvailableColors_FirstSeatPickedBlue_BlueNoLongerAvailable() {
        GameSession game = new GameSession(4, new Random());
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.BLUE);

        List<PlayerColor> available = game.getAvailableColors();

        assertEquals(List.of(PlayerColor.ORANGE, PlayerColor.WHITE, PlayerColor.RED), available);
    }

    @Test
    public void PickColor_FirstSeatPicksBlue_GetsStartingResourcesFromBank() {
        GameSession game = new GameSession(4, new Random());
        List<Integer> order = game.rollForStartingOrder();

        game.pickColor(PlayerColor.BLUE);

        assertEquals(1, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.LUMBER));
        assertEquals(1, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.ORE));
        assertEquals(1, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.BRICK));
        assertEquals(0, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.GRAIN));
        assertEquals(0, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.WOOL));
        assertEquals(2, game.getVictoryPointCount(PlayerColor.BLUE));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.LUMBER));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.ORE));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.BRICK));
        assertEquals(19, game.getBankResourceCount(ResourceCardType.GRAIN));
        assertEquals(19, game.getBankResourceCount(ResourceCardType.WOOL));
        assertEquals(order.get(1), game.getSeatToPick());
    }

    @Test
    public void PickColor_ColorAlreadyTaken_ThrowsIllegalStateException() {
        GameSession game = new GameSession(4, new Random());
        List<Integer> order = game.rollForStartingOrder();
        game.pickColor(PlayerColor.BLUE);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.pickColor(PlayerColor.BLUE));

        assertEquals("BLUE is already taken", exception.getMessage());
        assertEquals(order.get(1), game.getSeatToPick());
    }

    @Test
    public void PickColor_RedInThreePlayerGame_ThrowsIllegalStateException() {
        GameSession game = new GameSession(3, new Random());
        List<Integer> order = game.rollForStartingOrder();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.pickColor(PlayerColor.RED));

        assertEquals("RED is not in play", exception.getMessage());
        assertEquals(order.get(0), game.getSeatToPick());
    }

    @Test
    public void PickColor_NullColor_ThrowsIllegalArgumentException() {
        GameSession game = new GameSession(4, new Random());
        game.rollForStartingOrder();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> game.pickColor(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    public void PickColor_LastSeatPicks_TurnOrderFollowsPickOrder() {
        GameSession game = new GameSession(3, new Random());
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.WHITE);
        game.pickColor(PlayerColor.BLUE);

        game.pickColor(PlayerColor.ORANGE);

        assertEquals(List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE), game.getTurnOrder());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertEquals(List.of(), game.getAvailableColors());
    }

    @Test
    public void PickColor_EveryonePicked_ThrowsIllegalStateException() {
        GameSession game = new GameSession(3, new Random());
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.WHITE);
        game.pickColor(PlayerColor.BLUE);
        game.pickColor(PlayerColor.ORANGE);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.pickColor(PlayerColor.RED));

        assertEquals("Players are not picking colors", exception.getMessage());
    }

    @Test
    public void PickColor_FirstSeatPicksRed_GetsTwoLumber() {
        GameSession game = new GameSession(4, new Random());
        game.rollForStartingOrder();

        game.pickColor(PlayerColor.RED);

        assertEquals(1, game.getResourceCount(PlayerColor.RED, ResourceCardType.GRAIN));
        assertEquals(2, game.getResourceCount(PlayerColor.RED, ResourceCardType.LUMBER));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.GRAIN));
        assertEquals(17, game.getBankResourceCount(ResourceCardType.LUMBER));
    }

    @Test
    public void GetCurrentColor_StillPicking_ThrowsIllegalStateException() {
        GameSession game = new GameSession(4, new Random());
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.BLUE);

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::getCurrentColor);

        assertEquals("Players are still picking colors", exception.getMessage());
    }

    @Test
    public void GetResourceCount_ColorNotPicked_ThrowsIllegalArgumentException() {
        GameSession game = new GameSession(4, new Random());
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.BLUE);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> game.getResourceCount(PlayerColor.ORANGE, ResourceCardType.LUMBER));

        assertEquals("No player has picked ORANGE", exception.getMessage());
    }

    @Test
    public void GetVictoryPointCount_NullColor_ThrowsIllegalArgumentException() {
        GameSession game = new GameSession(4, new Random());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> game.getVictoryPointCount(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    public void GetBankResourceCount_NullType_ThrowsIllegalArgumentException() {
        GameSession game = new GameSession(4, new Random());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> game.getBankResourceCount(null));

        assertEquals("Resource type is required", exception.getMessage());
    }

    @Test
    public void PickColor_NotRolledYet_ThrowsIllegalStateException() {
        GameSession game = new GameSession(4, new Random());

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.pickColor(PlayerColor.BLUE));

        assertEquals("Players are not picking colors", exception.getMessage());
        assertEquals(List.of(PlayerColor.BLUE, PlayerColor.ORANGE, PlayerColor.WHITE, PlayerColor.RED),
                game.getAvailableColors());
    }

    @Test
    public void RollDice_StillPicking_ThrowsIllegalStateException() {
        GameSession game = new GameSession(3, new Random());
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.WHITE);

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::rollDice);

        assertEquals("Players are still picking colors", exception.getMessage());
    }

    @Test
    public void RollDice_SevenRolled_ReturnsBothDiceAndNobodyCollects() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));

        DiceRoll roll = game.rollDice();

        assertEquals(3, roll.getFirstDie());
        assertEquals(4, roll.getSecondDie());
        assertEquals(7, roll.getTotal());
        for (PlayerColor color : game.getTurnOrder()) {
            assertEquals(3, totalResources(game, color), color.name());
        }
        assertEquals(17, game.getBankResourceCount(ResourceCardType.ORE));
        assertEquals(17, game.getBankResourceCount(ResourceCardType.LUMBER));
    }

    @Test
    public void RollDice_EightRolled_SettlementsOnEightHexesCollect() {
        GameSession game = startedThreePlayerGame(diceRolling(2, 6));

        game.rollDice();

        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
        assertEquals(2, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.LUMBER));
        assertEquals(4, totalResources(game, PlayerColor.WHITE));
        assertEquals(4, totalResources(game, PlayerColor.BLUE));
        assertEquals(3, totalResources(game, PlayerColor.ORANGE));
        assertEquals(16, game.getBankResourceCount(ResourceCardType.ORE));
        assertEquals(16, game.getBankResourceCount(ResourceCardType.LUMBER));
    }

    @Test
    public void RollDice_AlreadyRolledThisTurn_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame();
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::rollDice);

        assertEquals("WHITE already rolled this turn", exception.getMessage());
    }

    @Test
    public void RollDice_NextPlayersTurn_CanRollAgain() {
        GameSession game = startedThreePlayerGame(diceRolling(1, 1, 1, 1));
        game.rollDice();
        game.endTurn();

        DiceRoll roll = game.rollDice();

        assertTrue(roll.getTotal() >= 2 && roll.getTotal() <= 12);
    }

    @Test
    public void EndTurn_NotRolledYet_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame();

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::endTurn);

        assertEquals("WHITE must roll before ending the turn", exception.getMessage());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
    }

    @Test
    public void EndTurn_WhiteRolled_BluesTurn() {
        GameSession game = startedThreePlayerGame(diceRolling(1, 1));
        game.rollDice();

        game.endTurn();

        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
    }

    @Test
    public void EndTurn_LastPlayerEndsTurn_WrapsToFirstPlayer() {
        GameSession game = startedThreePlayerGame(diceRolling(1, 1, 1, 1, 1, 1));
        for (int turn = 0; turn < 3; turn++) {
            game.rollDice();
            game.endTurn();
        }

        PlayerColor current = game.getCurrentColor();

        assertEquals(PlayerColor.WHITE, current);
    }

    @Test
    public void EndTurn_StillPicking_ThrowsIllegalStateException() {
        GameSession game = new GameSession(3, new Random());
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.WHITE);

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::endTurn);

        assertEquals("Players are still picking colors", exception.getMessage());
    }

    @Test
    public void Constructor_NullDice_ThrowsIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new GameSession(3, new Random(), null));

        assertEquals("Dice are required to start a game", exception.getMessage());
    }

    @Test
    public void GetBoard_ThreePlayers_BoardWithoutRed() {
        GameSession game = new GameSession(3, new Random());

        GameBoard board = game.getBoard();

        assertEquals(Set.of(PlayerColor.ORANGE, PlayerColor.BLUE, PlayerColor.WHITE),
                board.getStartingResourceNodes().keySet());
    }

    @Test
    public void GetStartingRolls_FourPlayersRolled_FirstRoundHasEverySeat() {
        GameSession game = new GameSession(4, new Random());
        game.rollForStartingOrder();

        List<Map<Integer, DiceRoll>> rolls = game.getStartingRolls();

        assertEquals(Set.of(1, 2, 3, 4), rolls.get(0).keySet());
    }

    @Test
    public void BuildRoad_NotRolledYet_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame();

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.buildRoad(24));

        assertEquals("WHITE must roll before building", exception.getMessage());
        assertEquals(Optional.empty(), game.getBoard().getEdges().get(24).getRoadColor());
    }

    @Test
    public void BuildRoad_LegalEdgeAndExactCost_PaysBankAndPlacesRoad() {
        GameSession game = startedThreePlayerGame(diceRolling(1, 1));
        game.rollDice();

        game.buildRoad(24);

        assertEquals(Optional.of(PlayerColor.WHITE), game.getBoard().getEdges().get(24).getRoadColor());
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.BRICK));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.LUMBER));
        assertEquals(12, game.getRoadsRemaining(PlayerColor.WHITE));
    }

    @Test
    public void BuildRoad_IllegalEdge_ThrowsAndKeepsCards() {
        GameSession game = startedThreePlayerGame(diceRolling(1, 1));
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.buildRoad(0));

        assertEquals("Edge 0 is not a legal spot for a WHITE road", exception.getMessage());
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(13, game.getRoadsRemaining(PlayerColor.WHITE));
    }

    @Test
    public void BuildRoad_OneCardShort_ThrowsAndChangesNothing() {
        GameSession game = startedThreePlayerGame(diceRolling(1, 1));
        game.rollDice();
        game.buildRoad(24);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.buildRoad(23));

        assertEquals("WHITE cannot afford a road", exception.getMessage());
        assertEquals(Optional.empty(), game.getBoard().getEdges().get(23).getRoadColor());
        assertEquals(12, game.getRoadsRemaining(PlayerColor.WHITE));
    }

    @Test
    public void BuildSettlement_CollectedTheCost_PlacesSettlementAndScoresPoint() {
        GameSession game = startedThreePlayerGame(diceRolling(2, 3, 3, 3, 5, 6, 1, 1));
        game.rollDice();
        game.buildRoad(24);
        game.endTurn();
        game.rollDice();
        game.endTurn();
        game.rollDice();
        game.endTurn();
        game.rollDice();

        game.buildSettlement(17);

        Node corner = game.getBoard().getNodes().get(17);
        assertEquals(BuildingType.SETTLEMENT, corner.getBuildingType());
        assertEquals(Optional.of(PlayerColor.WHITE), corner.getBuildingColor());
        assertEquals(0, totalResources(game, PlayerColor.WHITE));
        assertEquals(3, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(2, game.getSettlementsRemaining(PlayerColor.WHITE));
    }

    @Test
    public void BuildSettlement_IllegalCorner_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(diceRolling(1, 1));
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.buildSettlement(0));

        assertEquals("Node 0 is not a legal spot for a WHITE settlement", exception.getMessage());
    }

    @Test
    public void BuildCity_CollectedTheCost_UpgradesSettlementAndScoresPoint() {
        GameSession game = startedThreePlayerGame(diceRolling(2, 6, 2, 6, 2, 6, 6, 6));
        for (int turn = 0; turn < 3; turn++) {
            game.rollDice();
            game.endTurn();
        }
        game.rollDice();

        game.buildCity(19);

        Node corner = game.getBoard().getNodes().get(19);
        assertEquals(BuildingType.CITY, corner.getBuildingType());
        assertEquals(Optional.of(PlayerColor.WHITE), corner.getBuildingColor());
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.GRAIN));
        assertEquals(3, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(3, game.getCitiesRemaining(PlayerColor.WHITE));
        assertEquals(4, game.getSettlementsRemaining(PlayerColor.WHITE));
        assertEquals(17, game.getBankResourceCount(ResourceCardType.ORE));
        assertEquals(17, game.getBankResourceCount(ResourceCardType.GRAIN));
    }

    @Test
    public void BuildCity_OpponentsSettlement_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(diceRolling(1, 1));
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.buildCity(13));

        assertEquals("Node 13 is not a legal spot for a WHITE city", exception.getMessage());
    }

    @Test
    public void BuildRoad_StillPicking_ThrowsIllegalStateException() {
        GameSession game = new GameSession(3, new Random());
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.WHITE);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.buildRoad(24));

        assertEquals("Players are still picking colors", exception.getMessage());
    }

    @Test
    public void RollDice_SevenWithNobodyOverSeven_GoesStraightToMovingTheRobber() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));

        game.rollDice();

        assertEquals(RobberStep.MOVE, game.getRobberStep());
        assertEquals(Map.of(), game.getDiscardsOwed());
    }

    @Test
    public void RollDice_SevenWithSevenCards_NobodyDiscards() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(4));
        rollAndEndTurns(game, 4);

        game.rollDice();

        assertEquals(7, totalResources(game, PlayerColor.WHITE));
        assertEquals(7, totalResources(game, PlayerColor.ORANGE));
        assertEquals(RobberStep.MOVE, game.getRobberStep());
        assertEquals(Map.of(), game.getDiscardsOwed());
    }

    @Test
    public void RollDice_SevenWithEightCards_WhiteAndOrangeOweFour() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);

        game.rollDice();

        assertEquals(RobberStep.DISCARD, game.getRobberStep());
        assertEquals(Map.of(PlayerColor.WHITE, 4, PlayerColor.ORANGE, 4), game.getDiscardsOwed());
    }

    @Test
    public void RollDice_SevenWithNineCards_RollerAlsoOwesHalfRoundedDown() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(6));
        rollAndEndTurns(game, 6);

        game.rollDice();

        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertEquals(9, totalResources(game, PlayerColor.WHITE));
        assertEquals(RobberStep.DISCARD, game.getRobberStep());
        assertEquals(Map.of(PlayerColor.WHITE, 4, PlayerColor.ORANGE, 4), game.getDiscardsOwed());
    }

    @Test
    public void RollDice_NotSeven_NoRobber() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 3));
        RobberStep beforeRolling = game.getRobberStep();

        game.rollDice();

        assertEquals(RobberStep.NONE, beforeRolling);
        assertEquals(RobberStep.NONE, game.getRobberStep());
        assertEquals(Map.of(), game.getDiscardsOwed());
    }

    @Test
    public void Discard_WhiteOwesFour_ReturnsBrickToBank() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        game.discard(PlayerColor.WHITE, Map.of(ResourceCardType.BRICK, 4));

        assertEquals(2, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(16, game.getBankResourceCount(ResourceCardType.BRICK));
        assertEquals(Map.of(PlayerColor.ORANGE, 4), game.getDiscardsOwed());
        assertEquals(RobberStep.DISCARD, game.getRobberStep());
    }

    @Test
    public void Discard_LastPlayerDiscards_MovesOnToTheRobber() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();
        game.discard(PlayerColor.WHITE, Map.of(ResourceCardType.BRICK, 4));

        game.discard(PlayerColor.ORANGE, Map.of(ResourceCardType.GRAIN, 4));

        assertEquals(3, game.getResourceCount(PlayerColor.ORANGE, ResourceCardType.GRAIN));
        assertEquals(Map.of(), game.getDiscardsOwed());
        assertEquals(RobberStep.MOVE, game.getRobberStep());
    }

    @Test
    public void Discard_OneCardTooFew_ThrowsAndKeepsCards() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.discard(PlayerColor.WHITE, Map.of(ResourceCardType.BRICK, 3)));

        assertEquals("WHITE must discard 4 cards (was 3)", exception.getMessage());
        assertEquals(6, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
    }

    @Test
    public void Discard_OneCardTooMany_ThrowsAndKeepsCards() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.discard(PlayerColor.WHITE, Map.of(ResourceCardType.BRICK, 5)));

        assertEquals("WHITE must discard 4 cards (was 5)", exception.getMessage());
        assertEquals(6, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
    }

    @Test
    public void Discard_CardsNotHeld_ThrowsAndChangesNothing() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.discard(PlayerColor.WHITE, Map.of(ResourceCardType.ORE, 4)));

        assertEquals("WHITE has 0 ORE but tried to discard 4", exception.getMessage());
        assertEquals(8, totalResources(game, PlayerColor.WHITE));
        assertEquals(Map.of(PlayerColor.WHITE, 4, PlayerColor.ORANGE, 4), game.getDiscardsOwed());
    }

    @Test
    public void Discard_ZeroOfAType_ThrowsAndChangesNothing() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> game.discard(PlayerColor.WHITE, Map.of(ResourceCardType.BRICK, 4, ResourceCardType.ORE, 0)));

        assertEquals("Discard amounts must be at least 1 (was 0 ORE)", exception.getMessage());
        assertEquals(6, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
    }

    @Test
    public void Discard_PlayerOwesNothing_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.discard(PlayerColor.BLUE, Map.of(ResourceCardType.LUMBER, 1)));

        assertEquals("BLUE does not need to discard", exception.getMessage());
        assertEquals(1, game.getResourceCount(PlayerColor.BLUE, ResourceCardType.LUMBER));
    }

    @Test
    public void Discard_AlreadyDiscarded_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();
        game.discard(PlayerColor.WHITE, Map.of(ResourceCardType.BRICK, 4));

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.discard(PlayerColor.WHITE, Map.of(ResourceCardType.BRICK, 1)));

        assertEquals("WHITE does not need to discard", exception.getMessage());
        assertEquals(2, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
    }

    @Test
    public void Discard_NullCards_ThrowsIllegalArgumentException() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> game.discard(PlayerColor.WHITE, null));

        assertEquals("Cards to discard are required", exception.getMessage());
    }

    @Test
    public void Discard_NullColor_ThrowsIllegalArgumentException() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> game.discard(null, Map.of(ResourceCardType.BRICK, 4)));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    public void Discard_SeveralTypes_ReturnsEachToBank() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        game.discard(PlayerColor.WHITE,
                Map.of(ResourceCardType.GRAIN, 1, ResourceCardType.BRICK, 2, ResourceCardType.LUMBER, 1));

        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.GRAIN));
        assertEquals(4, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(14, game.getBankResourceCount(ResourceCardType.BRICK));
    }

    @Test
    public void MoveRobber_DiscardsPending_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.moveRobber(4));

        assertEquals("Players must discard before the robber moves", exception.getMessage());
        assertEquals(9, game.getBoard().getRobberTileId());
    }

    @Test
    public void MoveRobber_NoSevenRolled_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 3));
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.moveRobber(4));

        assertEquals("There is no robber to move", exception.getMessage());
        assertEquals(9, game.getBoard().getRobberTileId());
    }

    @Test
    public void MoveRobber_OnlyOwnSettlementThere_NobodyToRob() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();

        game.moveRobber(4);

        assertEquals(4, game.getBoard().getRobberTileId());
        assertEquals(Set.of(), game.getStealTargets());
        assertEquals(RobberStep.NONE, game.getRobberStep());
    }

    @Test
    public void MoveRobber_NextToBlueAndOrange_BothCanBeRobbed() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();

        game.moveRobber(13);

        assertEquals(13, game.getBoard().getRobberTileId());
        assertEquals(Set.of(PlayerColor.BLUE, PlayerColor.ORANGE), game.getStealTargets());
        assertEquals(RobberStep.STEAL, game.getRobberStep());
    }

    @Test
    public void MoveRobber_NextToOrangeOnly_OrangeCanBeRobbed() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();

        game.moveRobber(2);

        assertEquals(2, game.getBoard().getRobberTileId());
        assertEquals(Set.of(PlayerColor.ORANGE), game.getStealTargets());
        assertEquals(RobberStep.STEAL, game.getRobberStep());
    }

    @Test
    public void MoveRobber_SameTile_ThrowsAndStaysOnMove() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.moveRobber(9));

        assertEquals("The robber is already on tile 9", exception.getMessage());
        assertEquals(RobberStep.MOVE, game.getRobberStep());
    }

    @Test
    public void Steal_FromOrange_MovesOneCardToWhite() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();
        game.moveRobber(2);
        Map<ResourceCardType, Integer> whiteBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> orangeBefore = hand(game, PlayerColor.ORANGE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        game.steal(PlayerColor.ORANGE);

        assertEquals(4, totalResources(game, PlayerColor.WHITE));
        assertEquals(2, totalResources(game, PlayerColor.ORANGE));
        for (ResourceCardType type : ResourceCardType.values()) {
            int gained = game.getResourceCount(PlayerColor.WHITE, type) - whiteBefore.get(type);
            int lost = orangeBefore.get(type) - game.getResourceCount(PlayerColor.ORANGE, type);
            assertEquals(lost, gained);
        }
        assertEquals(bankBefore, bankSupply(game));
        assertEquals(RobberStep.NONE, game.getRobberStep());
    }

    @Test
    public void Steal_FromBlueWhenBothCanBeRobbed_MovesOneCardToWhite() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();
        game.moveRobber(13);
        Map<ResourceCardType, Integer> whiteBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> blueBefore = hand(game, PlayerColor.BLUE);

        game.steal(PlayerColor.BLUE);

        assertEquals(4, totalResources(game, PlayerColor.WHITE));
        assertEquals(2, totalResources(game, PlayerColor.BLUE));
        for (ResourceCardType type : ResourceCardType.values()) {
            int gained = game.getResourceCount(PlayerColor.WHITE, type) - whiteBefore.get(type);
            int lost = blueBefore.get(type) - game.getResourceCount(PlayerColor.BLUE, type);
            assertEquals(lost, gained);
        }
        assertEquals(RobberStep.NONE, game.getRobberStep());
    }

    @Test
    public void Steal_PlayerNotNextToRobber_ThrowsAndChangesNothing() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();
        game.moveRobber(2);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.steal(PlayerColor.BLUE));

        assertEquals("BLUE cannot be robbed", exception.getMessage());
        assertEquals(3, totalResources(game, PlayerColor.BLUE));
        assertEquals(3, totalResources(game, PlayerColor.WHITE));
        assertEquals(RobberStep.STEAL, game.getRobberStep());
    }

    @Test
    public void Steal_RobberNotMovedYet_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> game.steal(PlayerColor.ORANGE));

        assertEquals("There is nobody to steal from", exception.getMessage());
    }

    @Test
    public void Steal_NullColor_ThrowsIllegalArgumentException() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();
        game.moveRobber(2);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> game.steal(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    public void MoveRobber_NextPlayerHasNoCards_NobodyToRob() {
        GameSession game = startedThreePlayerGame(diceRolling(1, 1, 1, 1, 3, 4, 3, 4));
        rollAndEndTurns(game, 1);
        game.rollDice();
        game.buildRoad(45);
        game.endTurn();
        game.rollDice();
        game.moveRobber(16);
        game.steal(PlayerColor.BLUE);
        game.endTurn();
        game.rollDice();

        game.moveRobber(12);

        assertEquals(0, totalResources(game, PlayerColor.BLUE));
        assertEquals(Set.of(), game.getStealTargets());
        assertEquals(RobberStep.NONE, game.getRobberStep());
    }

    @Test
    public void EndTurn_DiscardsPending_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(sixesThenSeven(5));
        rollAndEndTurns(game, 5);
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::endTurn);

        assertEquals("ORANGE must finish with the robber before ending the turn", exception.getMessage());
        assertEquals(PlayerColor.ORANGE, game.getCurrentColor());
    }

    @Test
    public void EndTurn_RobberNotMoved_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::endTurn);

        assertEquals("WHITE must finish with the robber before ending the turn", exception.getMessage());
    }

    @Test
    public void EndTurn_StealPending_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();
        game.moveRobber(2);

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::endTurn);

        assertEquals("WHITE must finish with the robber before ending the turn", exception.getMessage());
    }

    @Test
    public void EndTurn_AfterStealing_BluesTurn() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();
        game.moveRobber(2);
        game.steal(PlayerColor.ORANGE);

        game.endTurn();

        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
        assertEquals(RobberStep.NONE, game.getRobberStep());
    }

    @Test
    public void BuildRoad_RobberNotMoved_ThrowsAndBuildsNothing() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> game.buildRoad(24));

        assertEquals("WHITE must finish with the robber before building", exception.getMessage());
        assertEquals(Optional.empty(), game.getBoard().getEdges().get(24).getRoadColor());
    }

    @Test
    public void RollDice_RobberOnBrickHex_WhiteGetsNoBrick() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4, 3, 3));
        game.rollDice();
        game.moveRobber(4);
        game.endTurn();

        game.rollDice();

        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(3, game.getResourceCount(PlayerColor.ORANGE, ResourceCardType.GRAIN));
    }

    @Test
    public void BuildRoad_FourVsFiveSegments_AwardsLongestRoadAtFive() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 3));
        game.rollDice();
        game.getBoard().buildRoad(24, PlayerColor.WHITE); // bypass GameSession to build without needing resources
        game.getBoard().buildRoad(18, PlayerColor.WHITE);
        giveResourcesAndBuildRoad(game, 10); // build road through GameSession to trigger longest road calculation
        assertEquals(Optional.empty(), game.getLongestRoadHolder());
        assertEquals(2, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(2, game.getPublicVictoryPointCount(PlayerColor.WHITE));

        giveResourcesAndBuildRoad(game, 6);

        assertEquals(Optional.of(PlayerColor.WHITE), game.getLongestRoadHolder());
        assertEquals(4, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(4, game.getPublicVictoryPointCount(PlayerColor.WHITE));
    }

    @Test
    public void BuildRoad_TieThenStrictlyLonger_HolderKeepsOnTieAndLosesOnLonger() {
        GameSession game = startedThreePlayerGame(diceRolling(4, 4, 4, 1));
        game.rollDice();
        game.getBoard().buildRoad(24, PlayerColor.WHITE); // bypass GameSession to build without needing resources
        game.getBoard().buildRoad(18, PlayerColor.WHITE);
        game.getBoard().buildRoad(10, PlayerColor.WHITE);
        giveResourcesAndBuildRoad(game, 6); // build road through GameSession to trigger longest road calculation
        game.endTurn();

        game.rollDice();
        game.getBoard().buildRoad(63, PlayerColor.BLUE);
        game.getBoard().buildRoad(68, PlayerColor.BLUE);
        game.getBoard().buildRoad(69, PlayerColor.BLUE);
        giveResourcesAndBuildRoad(game, 70);
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLongestRoadHolder());

        // Extend BLUE to 6 segments to take Longest Road
        giveResourcesAndBuildRoad(game, 71);
        assertEquals(Optional.of(PlayerColor.BLUE), game.getLongestRoadHolder());
        assertEquals(4, game.getVictoryPointCount(PlayerColor.BLUE));
        assertEquals(2, game.getVictoryPointCount(PlayerColor.WHITE));
    }

    @Test
    public void BuildSettlement_BreaksHolderRoad_UpdatesHolderAccordingToTieAndFiveRule() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 1, 3, 2));
        game.rollDice();
        game.getBoard().buildRoad(30, PlayerColor.WHITE); // bypass GameSession to build without needing resources
        game.getBoard().buildRoad(29, PlayerColor.WHITE);
        game.getBoard().buildRoad(36, PlayerColor.WHITE);
        giveResourcesAndBuildRoad(game, 44); // build road through GameSession to trigger longest road calculation
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLongestRoadHolder());
        game.endTurn();

        // Place an opponent settlement on node 33 to split WHITE's chain into 3 and 2, take longest road and win
        game.rollDice();
        Player blue = playerByColor(game, PlayerColor.BLUE);
        for (int i = 0; i < 5; i++) {
            blue.collectDevCard(DevCardType.VICTORY_POINT);
        }
        game.getBoard().buildRoad(59, PlayerColor.BLUE); // bypass GameSession to build without needing resources
        game.getBoard().buildRoad(64, PlayerColor.BLUE);
        game.getBoard().buildRoad(70, PlayerColor.BLUE);
        game.getBoard().buildRoad(45, PlayerColor.BLUE);
        game.buildSettlement(33);

        assertEquals(Optional.of(PlayerColor.BLUE), game.getLongestRoadHolder());
        assertEquals(10, game.getVictoryPointCount(PlayerColor.BLUE));
        assertEquals(Optional.of(PlayerColor.BLUE), game.getWinner());
    }

    @Test
    public void BuildSettlement_BreaksHolderRoadLeavingTwoTied_NobodyHoldsLongestRoad() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 1, 3, 2));
        game.rollDice();
        game.getBoard().buildRoad(30, PlayerColor.WHITE); // bypass GameSession to build without needing resources
        game.getBoard().buildRoad(29, PlayerColor.WHITE);
        game.getBoard().buildRoad(36, PlayerColor.WHITE);
        giveResourcesAndBuildRoad(game, 44); // build road through GameSession to trigger longest road calculation
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLongestRoadHolder());
        assertEquals(4, game.getVictoryPointCount(PlayerColor.WHITE));
        game.endTurn();

        // ORANGE and BLUE both reach 5 segments, then BLUE's settlement on node 33 cuts WHITE's road to 4
        game.rollDice();
        game.getBoard().buildRoad(16, PlayerColor.ORANGE); // bypass GameSession to build without needing resources
        game.getBoard().buildRoad(17, PlayerColor.ORANGE);
        game.getBoard().buildRoad(22, PlayerColor.ORANGE);
        game.getBoard().buildRoad(32, PlayerColor.ORANGE);
        game.getBoard().buildRoad(59, PlayerColor.BLUE);
        game.getBoard().buildRoad(64, PlayerColor.BLUE);
        game.getBoard().buildRoad(70, PlayerColor.BLUE);
        game.getBoard().buildRoad(45, PlayerColor.BLUE);
        game.buildSettlement(33);

        assertEquals(Optional.empty(), game.getLongestRoadHolder());
        assertEquals(2, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(3, game.getVictoryPointCount(PlayerColor.BLUE));
        assertEquals(Optional.empty(), game.getWinner());
    }

    @Test
    public void EndTurn_TwoVsThreeKnights_AwardsLargestArmyAtThree() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 2));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        white.collectDevCard(DevCardType.KNIGHT);
        white.collectDevCard(DevCardType.KNIGHT);
        playKnights(white, 1);
        game.playKnight();
        game.moveRobber(0);
        assertEquals(Optional.empty(), game.getLargestArmyHolder());
        white.endTurn();

        white.collectDevCard(DevCardType.KNIGHT);
        game.playKnight();
        game.moveRobber(9);
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLargestArmyHolder());
        assertEquals(4, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(4, game.getPublicVictoryPointCount(PlayerColor.WHITE));
    }

    @Test
    public void EndTurn_TieThenMoreKnights_HolderKeepsOnTieAndLosesOnMore() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 3, 3, 3));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        Player blue = playerByColor(game, PlayerColor.BLUE);

        white.collectDevCard(DevCardType.KNIGHT);
        white.collectDevCard(DevCardType.KNIGHT);
        white.collectDevCard(DevCardType.KNIGHT);
        playKnights(white, 2);
        game.playKnight();
        game.moveRobber(0);
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLargestArmyHolder());
        game.endTurn();

        game.rollDice();
        blue.collectDevCard(DevCardType.KNIGHT);
        blue.collectDevCard(DevCardType.KNIGHT);
        blue.collectDevCard(DevCardType.KNIGHT);
        playKnights(blue, 2);
        game.playKnight();
        game.moveRobber(9);
        assertEquals(Optional.of(PlayerColor.WHITE), game.getLargestArmyHolder());

        blue.endTurn();
        blue.collectDevCard(DevCardType.KNIGHT);
        game.playKnight();
        game.moveRobber(0);
        assertEquals(Optional.of(PlayerColor.BLUE), game.getLargestArmyHolder());
        assertEquals(4, game.getVictoryPointCount(PlayerColor.BLUE));
        assertEquals(2, game.getVictoryPointCount(PlayerColor.WHITE));
    }

    @Test
    public void BuildCity_ReachesTenPointsOnOwnTurn_SetsWinnerImmediately() {
        GameSession game = startedThreePlayerGame(diceRolling(4, 4));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        for (int i = 0; i < 7; i++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        assertEquals(9, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.empty(), game.getWinner());

        white.collectResource(ResourceCardType.ORE, 2);
        white.collectResource(ResourceCardType.GRAIN, 1);
        game.buildCity(19);

        assertEquals(10, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(3, game.getPublicVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.of(PlayerColor.WHITE), game.getWinner());
    }

    @Test
    public void EndTurn_OtherPlayerHasTenPoints_WinsWhenOwnTurnStarts() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 3));
        game.rollDice();
        Player blue = playerByColor(game, PlayerColor.BLUE);
        for (int i = 0; i < 8; i++) {
            blue.collectDevCard(DevCardType.VICTORY_POINT);
        }
        assertEquals(10, game.getVictoryPointCount(PlayerColor.BLUE));
        assertEquals(Optional.empty(), game.getWinner());

        game.endTurn();

        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
        assertEquals(Optional.of(PlayerColor.BLUE), game.getWinner());
    }

    @Test
    public void PlayerMoves_AfterWinnerSet_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 1));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        for (int i = 0; i < 6; i++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        game.getBoard().buildRoad(30, PlayerColor.WHITE); // bypass GameSession to build without needing resources
        game.getBoard().buildRoad(29, PlayerColor.WHITE);
        game.getBoard().buildRoad(36, PlayerColor.WHITE);
        giveResourcesAndBuildRoad(game, 44); // build road through GameSession to trigger longest road calculation

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::endTurn);
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, game::rollDice);
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, () -> game.buildRoad(30));
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, () -> game.buildSettlement(18));
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, () -> game.buildCity(29));
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, () -> {
            game.discard(PlayerColor.BLUE, Map.of(ResourceCardType.BRICK, 1));
        });
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, () -> game.moveRobber(0));
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, () -> game.steal(PlayerColor.BLUE));
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
    }

    @Test
    public void BuyDevelopmentCard_VictoryPointReachesTenPoints_SetsWinnerImmediately() {
        GameSession game = startedThreePlayerGame(diceRolling(4, 4));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        for (int i = 0; i < 7; i++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        assertEquals(9, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.empty(), game.getWinner());

        int deckBefore = game.getDevelopmentCardsRemaining();
        DevCardType drawn = null;
        while (game.getDevelopmentCardsRemaining() > 0) {
            giveCardFromBank(game, white, ResourceCardType.ORE, 1);
            giveCardFromBank(game, white, ResourceCardType.WOOL, 1);
            giveCardFromBank(game, white, ResourceCardType.GRAIN, 1);
            drawn = game.buyDevelopmentCard();
            if (drawn == DevCardType.VICTORY_POINT) {
                break;
            }
        }

        assertEquals(DevCardType.VICTORY_POINT, drawn);
        assertEquals(10, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.of(PlayerColor.WHITE), game.getWinner());
        assertTrue(game.getDevelopmentCardsRemaining() < deckBefore);
    }

    @Test
    public void PlayKnight_ThirdKnightReachesTenPointsViaLargestArmy_SetsWinnerImmediately() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 2));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        for (int i = 0; i < 6; i++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        white.collectDevCard(DevCardType.KNIGHT);
        white.collectDevCard(DevCardType.KNIGHT);
        white.collectDevCard(DevCardType.KNIGHT);
        playKnights(white, 2);
        assertEquals(8, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.empty(), game.getWinner());

        game.playKnight();

        assertEquals(Optional.of(PlayerColor.WHITE), game.getLargestArmyHolder());
        assertEquals(10, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.of(PlayerColor.WHITE), game.getWinner());
    }

    @Test
    public void PlaceFreeRoad_ExtendsRoadToFive_AwardsLongestRoadAndChecksWinner() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 2));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        for (int i = 0; i < 4; i++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        game.getBoard().buildRoad(24, PlayerColor.WHITE);
        game.getBoard().buildRoad(18, PlayerColor.WHITE);
        game.getBoard().buildRoad(10, PlayerColor.WHITE);
        assertEquals(Optional.empty(), game.getLongestRoadHolder());
        assertEquals(6, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.empty(), game.getWinner());

        white.collectDevCard(DevCardType.ROAD_BUILDING);
        white.endTurn();
        game.playRoadBuilding();
        game.placeFreeRoad(6);

        assertEquals(Optional.of(PlayerColor.WHITE), game.getLongestRoadHolder());
        assertEquals(8, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.empty(), game.getWinner());
    }

    @Test
    public void PlaceFreeRoad_ExtendsRoadToFiveAndReachesTenPoints_SetsWinnerImmediately() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 2));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        for (int i = 0; i < 6; i++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        game.getBoard().buildRoad(24, PlayerColor.WHITE);
        game.getBoard().buildRoad(18, PlayerColor.WHITE);
        game.getBoard().buildRoad(10, PlayerColor.WHITE);

        white.collectDevCard(DevCardType.ROAD_BUILDING);
        white.endTurn();
        game.playRoadBuilding();
        game.placeFreeRoad(6);

        assertEquals(Optional.of(PlayerColor.WHITE), game.getLongestRoadHolder());
        assertEquals(10, game.getVictoryPointCount(PlayerColor.WHITE));
        assertEquals(Optional.of(PlayerColor.WHITE), game.getWinner());
    }

    @Test
    public void DevCardActions_AfterWinnerSet_ThrowsIllegalStateException() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 1));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        for (int i = 0; i < 6; i++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        game.getBoard().buildRoad(30, PlayerColor.WHITE); // bypass GameSession to build without needing resources
        game.getBoard().buildRoad(29, PlayerColor.WHITE);
        game.getBoard().buildRoad(36, PlayerColor.WHITE);
        giveResourcesAndBuildRoad(game, 44); // build road through GameSession to trigger longest road calculation
        int deckBefore = game.getDevelopmentCardsRemaining();

        IllegalStateException exception = assertThrows(IllegalStateException.class, game::buyDevelopmentCard);
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, game::playKnight);
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, game::playRoadBuilding);
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, () -> game.placeFreeRoad(45));
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, () -> {
            game.playYearOfPlenty(ResourceCardType.BRICK, ResourceCardType.BRICK);
        });
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        exception = assertThrows(IllegalStateException.class, () -> game.playMonopoly(ResourceCardType.BRICK));
        assertTrue(exception.getMessage().contains("Game is over; WHITE has already won"));
        assertEquals(deckBefore, game.getDevelopmentCardsRemaining());
    }

    @Test
    public void Trade_FourToOneBankTradeWithExactCards_TransfersFourToBankAndGivesOne() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.LUMBER, 4);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        Set<ResourceCardType> allResources = Set.of(ResourceCardType.values());
        assertEquals(allResources, HarborType.NONE.getAcceptedResources());
        game.trade(HarborType.NONE, ResourceCardType.LUMBER, ResourceCardType.ORE);

        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
        assertEquals(bankBefore.get(ResourceCardType.LUMBER) + 4,
                game.getBankResourceCount(ResourceCardType.LUMBER));
        assertEquals(bankBefore.get(ResourceCardType.ORE) - 1,
                game.getBankResourceCount(ResourceCardType.ORE));
    }

    @Test
    public void Trade_ThreeToOneGenericHarborWithSettlement_TransfersThreeToBankAndGivesOne() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.BRICK, 3);
        game.getBoard().getNodes().get(1)
                .placeBuilding(BuildingType.SETTLEMENT, PlayerColor.WHITE);

        assertEquals(18, game.getBankResourceCount(ResourceCardType.WOOL));
        Set<ResourceCardType> allResources = Set.of(ResourceCardType.values());
        assertEquals(allResources, HarborType.GENERIC_THREE_FOR_ONE.getAcceptedResources());
        game.trade(HarborType.GENERIC_THREE_FOR_ONE, ResourceCardType.BRICK, ResourceCardType.WOOL);

        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.WOOL));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.BRICK));
        assertEquals(17, game.getBankResourceCount(ResourceCardType.WOOL));
    }

    @Test
    public void Trade_TwoToOneGrainHarbor_TransfersTwoGrainAndGivesOneOre() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.GRAIN, 2);
        game.getBoard().getNodes().get(3)
                .placeBuilding(BuildingType.SETTLEMENT, PlayerColor.WHITE);

        assertEquals(Set.of(ResourceCardType.GRAIN), HarborType.GRAIN_TWO_FOR_ONE.getAcceptedResources());
        game.trade(HarborType.GRAIN_TWO_FOR_ONE, ResourceCardType.GRAIN, ResourceCardType.ORE);

        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.GRAIN));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
        assertEquals(15, game.getBankResourceCount(ResourceCardType.GRAIN));
        assertEquals(16, game.getBankResourceCount(ResourceCardType.ORE));
    }

    @Test
    public void Trade_TwoToOneOreHarborWithCity_TransfersTwoOreAndGivesOneGrain() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.ORE, 2);
        game.getBoard().getNodes().get(14)
                .placeBuilding(BuildingType.CITY, PlayerColor.WHITE);

        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.GRAIN));
        game.trade(HarborType.ORE_TWO_FOR_ONE, ResourceCardType.ORE, ResourceCardType.GRAIN);

        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
        assertEquals(2, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.GRAIN));
        assertEquals(17, game.getBankResourceCount(ResourceCardType.ORE));
        assertEquals(13, game.getBankResourceCount(ResourceCardType.GRAIN));
    }

    @Test
    public void Trade_TwoToOneLumberHarbor_TransfersTwoLumberAndGivesOneBrick() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.LUMBER, 2);
        game.getBoard().getNodes().get(7)
                .placeBuilding(BuildingType.SETTLEMENT, PlayerColor.WHITE);

        game.trade(HarborType.LUMBER_TWO_FOR_ONE, ResourceCardType.LUMBER, ResourceCardType.BRICK);

        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(2, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.LUMBER));
        assertEquals(16, game.getBankResourceCount(ResourceCardType.BRICK));
    }

    @Test
    public void Trade_TwoToOneBrickHarbor_TransfersTwoBrickAndGivesOneWool() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.BRICK, 2);
        game.getBoard().getNodes().get(38)
                .placeBuilding(BuildingType.SETTLEMENT, PlayerColor.WHITE);

        game.trade(HarborType.BRICK_TWO_FOR_ONE, ResourceCardType.BRICK, ResourceCardType.WOOL);

        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.WOOL));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.BRICK));
        assertEquals(17, game.getBankResourceCount(ResourceCardType.WOOL));
    }

    @Test
    public void Trade_TwoToOneWoolHarbor_TransfersTwoWoolAndGivesOneLumber() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.WOOL, 2);
        game.getBoard().getNodes().get(46)
                .placeBuilding(BuildingType.SETTLEMENT, PlayerColor.WHITE);

        game.trade(HarborType.WOOL_TWO_FOR_ONE, ResourceCardType.WOOL, ResourceCardType.LUMBER);

        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.WOOL));
        assertEquals(2, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(18, game.getBankResourceCount(ResourceCardType.WOOL));
        assertEquals(16, game.getBankResourceCount(ResourceCardType.LUMBER));
    }

    @Test
    public void Trade_OneBelowRate_ThrowsIllegalStateExceptionWithoutMutatingState() {
        GameSession game = readySessionWithResource(
                PlayerColor.WHITE, ResourceCardType.LUMBER, 3);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalStateException.class,
                () -> game.trade(HarborType.NONE, ResourceCardType.LUMBER, ResourceCardType.ORE));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_OneAboveRate_LeavesExcessCardWithPlayer() {
        GameSession game = readySessionWithResource(
                PlayerColor.WHITE, ResourceCardType.LUMBER, 5);

        game.trade(HarborType.NONE, ResourceCardType.LUMBER, ResourceCardType.ORE);

        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.ORE));
    }

    @Test
    public void Trade_UnownedHarbor_ThrowsIllegalStateExceptionWithoutMutatingState() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.BRICK, 3);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalStateException.class,
                () -> game.trade(HarborType.GENERIC_THREE_FOR_ONE, ResourceCardType.BRICK, ResourceCardType.WOOL));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_OpponentOwnsHarbor_ThrowsIllegalStateExceptionWithoutMutatingState() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.GRAIN, 2);
        game.getBoard().getNodes().get(3)
                .placeBuilding(BuildingType.SETTLEMENT, PlayerColor.BLUE);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalStateException.class,
                () -> game.trade(HarborType.GRAIN_TWO_FOR_ONE, ResourceCardType.GRAIN, ResourceCardType.ORE));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_WrongResourceForTwoToOneHarbor_ThrowsIllegalArgumentExceptionWithoutMutatingState() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.LUMBER, 2);
        game.getBoard().getNodes().get(3)
                .placeBuilding(BuildingType.SETTLEMENT, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalArgumentException.class,
                () -> game.trade(HarborType.GRAIN_TWO_FOR_ONE, ResourceCardType.LUMBER, ResourceCardType.ORE));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_NullArguments_ThrowsIllegalArgumentExceptionWithoutMutatingState() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.LUMBER, 4);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalArgumentException.class,
                () -> game.trade(null, ResourceCardType.LUMBER, ResourceCardType.ORE));
        assertThrows(IllegalArgumentException.class,
                () -> game.trade(HarborType.NONE, null, ResourceCardType.ORE));
        assertThrows(IllegalArgumentException.class,
                () -> game.trade(HarborType.NONE, ResourceCardType.LUMBER, null));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_BankHasZeroRequestedResource_ThrowsIllegalStateExceptionWithoutMutatingState() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.LUMBER, 4);
        int allOre = game.getBankResourceCount(ResourceCardType.ORE);
        game.getBank().withdrawResource(ResourceCardType.ORE, allOre);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalStateException.class,
                () -> game.trade(HarborType.NONE, ResourceCardType.LUMBER, ResourceCardType.ORE));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_SameGiveAndReceiveResource_ThrowsIllegalArgumentExceptionWithoutMutatingState() {
        GameSession game = readySessionWithResource(PlayerColor.WHITE, ResourceCardType.LUMBER, 4);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalArgumentException.class,
                () -> game.trade(HarborType.NONE, ResourceCardType.LUMBER, ResourceCardType.LUMBER));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_BeforeRolling_ThrowsIllegalStateExceptionWithoutMutatingState() {
        GameSession game = startedThreePlayerGame(diceRolling(2, 2));
        Player white = playerByColor(game, PlayerColor.WHITE);
        giveCardFromBank(game, white, ResourceCardType.LUMBER, 4);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalStateException.class,
                () -> game.trade(HarborType.NONE, ResourceCardType.LUMBER, ResourceCardType.ORE));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_PendingRobberMove_ThrowsIllegalStateExceptionWithoutMutatingState() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 4));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        giveCardFromBank(game, white, ResourceCardType.LUMBER, 4);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalStateException.class,
                () -> game.trade(HarborType.NONE, ResourceCardType.LUMBER, ResourceCardType.ORE));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_PendingFreeRoads_ThrowsIllegalStateExceptionWithoutMutatingState() {
        GameSession game = startedThreePlayerGame(diceRolling(2, 2));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        giveCardFromBank(game, white, ResourceCardType.LUMBER, 4);
        white.collectDevCard(DevCardType.ROAD_BUILDING);
        white.endTurn();
        game.playRoadBuilding();
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalStateException.class,
                () -> game.trade(HarborType.NONE, ResourceCardType.LUMBER, ResourceCardType.ORE));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    @Test
    public void Trade_AfterWinnerSet_ThrowsIllegalStateExceptionWithoutMutatingState() {
        GameSession game = startedThreePlayerGame(diceRolling(3, 1));
        game.rollDice();
        Player white = playerByColor(game, PlayerColor.WHITE);
        for (int i = 0; i < 6; i++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        game.getBoard().buildRoad(30, PlayerColor.WHITE);
        game.getBoard().buildRoad(29, PlayerColor.WHITE);
        game.getBoard().buildRoad(36, PlayerColor.WHITE);
        giveResourcesAndBuildRoad(game, 44);
        giveCardFromBank(game, white, ResourceCardType.LUMBER, 4);
        Map<ResourceCardType, Integer> handBefore = hand(game, PlayerColor.WHITE);
        Map<ResourceCardType, Integer> bankBefore = bankSupply(game);

        assertThrows(IllegalStateException.class,
                () -> game.trade(HarborType.NONE, ResourceCardType.LUMBER, ResourceCardType.ORE));

        assertEquals(handBefore, hand(game, PlayerColor.WHITE));
        assertEquals(bankBefore, bankSupply(game));
    }

    private static GameSession startedThreePlayerGame() {
        return startedThreePlayerGame(new Dice(new Random()));
    }

    private static GameSession startedThreePlayerGame(Dice dice) {
        GameSession game = new GameSession(3, new Random(), dice);
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.WHITE);
        game.pickColor(PlayerColor.BLUE);
        game.pickColor(PlayerColor.ORANGE);
        return game;
    }

    private static Dice diceRolling(int... dice) {
        Random random = EasyMock.createStrictMock(Random.class);
        for (int die : dice) {
            EasyMock.expect(random.nextInt(6)).andReturn(die - 1);
        }
        EasyMock.replay(random);
        return new Dice(random);
    }

    private static int totalResources(GameSession game, PlayerColor color) {
        int total = 0;
        for (ResourceCardType type : ResourceCardType.values()) {
            total += game.getResourceCount(color, type);
        }
        return total;
    }

    private static Dice sixesThenSeven(int sixes) {
        int[] dice = new int[sixes * 2 + 2];
        Arrays.fill(dice, 3);
        dice[dice.length - 1] = 4;
        return diceRolling(dice);
    }

    private static void rollAndEndTurns(GameSession game, int turns) {
        for (int turn = 0; turn < turns; turn++) {
            game.rollDice();
            game.endTurn();
        }
    }

    private static Map<ResourceCardType, Integer> hand(GameSession game, PlayerColor color) {
        Map<ResourceCardType, Integer> hand = new EnumMap<>(ResourceCardType.class);
        for (ResourceCardType type : ResourceCardType.values()) {
            hand.put(type, game.getResourceCount(color, type));
        }
        return hand;
    }

    private static Map<ResourceCardType, Integer> bankSupply(GameSession game) {
        Map<ResourceCardType, Integer> supply = new EnumMap<>(ResourceCardType.class);
        for (ResourceCardType type : ResourceCardType.values()) {
            supply.put(type, game.getBankResourceCount(type));
        }
        return supply;
    }

    private static void giveResourcesAndBuildRoad(GameSession game, int edgeId) {
        Player current = playerByColor(game, game.getCurrentColor());
        current.collectResource(ResourceCardType.BRICK, 1);
        current.collectResource(ResourceCardType.LUMBER, 1);
        game.buildRoad(edgeId);
    }

    private static void playKnights(Player player, int count) {
        for (int i = 0; i < count; i++) {
            player.collectDevCard(DevCardType.KNIGHT);
            player.endTurn();
            player.useDevCard(DevCardType.KNIGHT);
            player.endTurn();
        }
    }

    private static Player playerByColor(GameSession game, PlayerColor color) {
        try {
            var field = GameSession.class.getDeclaredField("players");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<PlayerColor, Player> map = (Map<PlayerColor, Player>) field.get(game);
            return map.get(color);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void giveCardFromBank(GameSession game, Player player, ResourceCardType type, int amount) {
        game.getBank().withdrawResource(type, amount);
        player.collectResource(type, amount);
    }

    private static GameSession readySessionWithResource(
            PlayerColor color, ResourceCardType type, int desiredCount) {
        GameSession game = startedThreePlayerGame(diceRolling(2, 2));
        game.rollDice();
        Player player = playerByColor(game, color);
        int currentCount = player.getResourceCount(type);
        if (currentCount > desiredCount) {
            player.useResource(type, currentCount - desiredCount);
            game.getBank().depositResource(type, currentCount - desiredCount);
        } else if (currentCount < desiredCount) {
            giveCardFromBank(game, player, type, desiredCount - currentCount);
        }
        return game;
    }
}
