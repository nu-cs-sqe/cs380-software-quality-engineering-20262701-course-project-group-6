package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ManualTurnTest {
    @ParameterizedTest
    @EnumSource(value = SetupStep.class, names = {"SETTLEMENT", "ROAD"})
    void NormalActions_SetupStillPending_RejectBeforeChangingAnyState(SetupStep step) {
        for (Consumer<GameSession> action : normalActions()) {
            GameSession game = pickedGame();
            if (step == SetupStep.ROAD) {
                game.placeSetupSettlement(PlayerColor.WHITE, 0);
            }

            IllegalStateException error = assertThrows(IllegalStateException.class, () -> action.accept(game));

            assertEquals("Finish manual setup before playing", error.getMessage());
            assertEquals(step, game.getSetupStep());
            assertEquals(PlayerColor.WHITE, game.getCurrentColor());
            assertFalse(game.hasRolledThisTurn());
            assertEquals(RobberStep.NONE, game.getRobberStep());
            assertEquals(0, game.getFreeRoadsRemaining());
            assertEquals(25, game.getDevelopmentCardsRemaining());
            for (ResourceCardType type : ResourceCardType.values()) {
                assertEquals(19, game.getBankResourceCount(type));
                assertEquals(0, game.getResourceCount(PlayerColor.WHITE, type));
            }
        }
    }

    @Test
    void NormalActions_AfterLastSetupRoad_RollsBuildsAndAdvancesNormally() {
        GameSession game = pickedGame();
        for (int nodeId : List.of(19, 44, 13, 42, 40, 35)) {
            PlayerColor color = game.getCurrentColor();
            game.placeSetupSettlement(color, nodeId);
            game.placeSetupRoad(color, game.getSetupRoadSpots().iterator().next());
        }
        assertEquals(SetupStep.COMPLETE, game.getSetupStep());
        assertEquals(PlayerColor.WHITE, game.getCurrentColor());
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));

        assertEquals(6, game.rollDice().getTotal());
        assertEquals(1, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        game.buildRoad(25);

        assertEquals(12, game.getRoadsRemaining(PlayerColor.WHITE));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.BRICK));
        assertEquals(0, game.getResourceCount(PlayerColor.WHITE, ResourceCardType.LUMBER));
        game.endTurn();
        assertEquals(PlayerColor.BLUE, game.getCurrentColor());
        assertFalse(game.hasRolledThisTurn());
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

    private static GameSession pickedGame() {
        GameSession game = new GameSession(3, SetupMode.MANUAL, new Random(7), new FixedDice());
        game.rollForStartingOrder();
        for (PlayerColor color : List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE)) {
            game.pickColor(color);
        }
        return game;
    }

    private static final class FixedDice extends Dice {
        private FixedDice() {
            super(new Random(0));
        }

        @Override
        public DiceRoll roll() {
            return new DiceRoll(3, 3);
        }
    }
}
