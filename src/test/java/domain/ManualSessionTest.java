package domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ManualSessionTest {
    @ParameterizedTest
    @ValueSource(ints = {3, 4})
    void Constructor_ManualMode_StartsWithEmptyBoardAndFullBank(int count) {
        GameSession game = new GameSession(count, SetupMode.MANUAL, new Random(7));

        assertEquals(SetupMode.MANUAL, game.getSetupMode());
        assertTrue(game.getBoard().getNodes().stream().noneMatch(Node::isOccupied));
        assertTrue(game.getBoard().getEdges().stream().noneMatch(Edge::isOccupied));
        assertEquals(25, game.getDevelopmentCardsRemaining());
        for (ResourceCardType type : ResourceCardType.values()) {
            assertEquals(19, game.getBankResourceCount(type));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 5})
    void Constructor_ManualModeInvalidPlayerCount_ThrowsIllegalArgumentException(int count) {
        assertThrows(IllegalArgumentException.class,
                () -> new GameSession(count, SetupMode.MANUAL, new Random(7)));
    }

    @Test
    void Constructor_NullMode_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new GameSession(3, null, new Random(7)));
    }

    @Test
    void Constructor_ManualModeNullRandom_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new GameSession(3, SetupMode.MANUAL, null));
    }

    @Test
    void Constructor_ManualModeNullDice_ThrowsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new GameSession(3, new Random(7), null, SetupMode.MANUAL));
    }

    @Test
    void Constructor_ExplicitAndLegacyBeginnerModes_KeepOriginalPlacements() {
        GameSession explicit = new GameSession(3, SetupMode.BEGINNER, new Random(7));
        GameSession legacy = new GameSession(3, new Random(7));

        assertEquals(SetupMode.BEGINNER, legacy.getSetupMode());
        assertEquals(SetupMode.BEGINNER, explicit.getSetupMode());
        assertEquals(6, explicit.getBoard().getNodes().stream().filter(Node::isOccupied).count());
        assertEquals(legacy.getBoard().getStartingResourceNodes(), explicit.getBoard().getStartingResourceNodes());
    }
}
