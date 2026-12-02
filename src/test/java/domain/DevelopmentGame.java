package domain;

import java.util.Random;

final class DevelopmentGame {
    private final TotalDice dice = new TotalDice();
    private final GameSession game;

    DevelopmentGame(DevCardType... topCards) {
        game = new GameSession(3, new Random(seedFor(topCards)), dice);
        game.rollForStartingOrder();
        game.pickColor(PlayerColor.WHITE);
        game.pickColor(PlayerColor.BLUE);
        game.pickColor(PlayerColor.ORANGE);
    }

    GameSession game() {
        return game;
    }

    void roll(int total) {
        dice.total = total;
        game.rollDice();
    }

    void turn(int total) {
        roll(total);
        game.endTurn();
    }

    void fundPurchase() {
        turn(8);
        turn(5);
        turn(12);
    }

    void buyAndMature() {
        fundPurchase();
        roll(2);
        game.buyDevelopmentCard();
        game.endTurn();
        turn(2);
        turn(2);
    }

    private static long seedFor(DevCardType[] types) {
        long seed = 0;
        while (!hasPrefix(seed, types)) {
            seed++;
        }
        return seed;
    }

    private static boolean hasPrefix(long seed, DevCardType[] types) {
        DevelopmentDeck deck = new DevelopmentDeck(new Random(seed));
        for (DevCardType type : types) {
            if (deck.draw() != type) {
                return false;
            }
        }
        return true;
    }

    private static final class TotalDice extends Dice {
        private int total = 2;

        private TotalDice() {
            super(new Random(0));
        }

        @Override
        public DiceRoll roll() {
            int first = Math.min(6, total - 1);
            return new DiceRoll(first, total - first);
        }
    }
}
