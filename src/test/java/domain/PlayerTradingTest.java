package domain;

import org.junit.jupiter.api.Test;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerTradingTest {
    @Test
    void GetPendingTrade_NoOffer_ReturnsEmptyDuringSetupAndPlay() {
        GameSession setup = new GameSession(3, new Random(0));
        GameSession playing = TradingGame.ready();

        assertTrue(setup.getPendingTrade().isEmpty());
        assertTrue(playing.getPendingTrade().isEmpty());
    }

}
