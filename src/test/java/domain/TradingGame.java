package domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

final class TradingGame {
    private TradingGame() {
    }

    static GameSession ready() {
        GameSession game = picked();
        game.rollDice();
        return game;
    }

    static GameSession picked() {
        GameSession game = create(3, SetupMode.BEGINNER, 2);
        prepareHands(game);
        return game;
    }

    static GameSession manual() {
        return create(3, SetupMode.MANUAL, 2);
    }

    static GameSession fourPlayers() {
        GameSession game = create(4, SetupMode.BEGINNER, 2);
        prepareHands(game);
        setResource(game, PlayerColor.RED, ResourceCardType.GRAIN, 1);
        game.rollDice();
        return game;
    }

    static GameSession robber(RobberStep step) {
        GameSession game = create(3, SetupMode.BEGINNER, 7);
        prepareHands(game);
        if (step == RobberStep.DISCARD) {
            setResource(game, PlayerColor.WHITE, ResourceCardType.BRICK, 8);
        }
        game.rollDice();
        if (step == RobberStep.STEAL) {
            int hex = game.getBoard().getTiles().stream().map(Tile::getId)
                    .filter(id -> id != game.getBoard().getRobberTileId())
                    .filter(id -> game.getBoard().getColorsNextTo(id).contains(PlayerColor.BLUE))
                    .findFirst().orElseThrow();
            game.moveRobber(hex);
        }
        if (game.getRobberStep() != step) {
            throw new AssertionError("Expected " + step + " but was " + game.getRobberStep());
        }
        return game;
    }

    static GameSession won() {
        GameSession game = ready();
        Player white = player(game, PlayerColor.WHITE);
        for (int point = 0; point < 7; point++) {
            white.collectDevCard(DevCardType.VICTORY_POINT);
        }
        setResource(game, PlayerColor.WHITE, ResourceCardType.GRAIN, 2);
        setResource(game, PlayerColor.WHITE, ResourceCardType.ORE, 3);
        game.buildCity(game.getBoard().getCitySpots(PlayerColor.WHITE).iterator().next());
        if (game.getWinner().isEmpty()) {
            throw new AssertionError("Expected a winner");
        }
        return game;
    }

    static void setResource(GameSession game, PlayerColor color, ResourceCardType type, int count) {
        Player player = player(game, color);
        int existing = player.getResourceCount(type);
        if (existing > 0) {
            player.useResource(type, existing);
            game.getBank().depositResource(type, existing);
        }
        if (count > 0) {
            game.getBank().withdrawResource(type, count);
            player.collectResource(type, count);
        }
    }

    static List<Object> state(GameSession game) {
        List<Object> state = outsideTrade(game);
        for (PlayerColor color : game.getTurnOrder()) {
            for (ResourceCardType type : ResourceCardType.values()) {
                state.add(game.getResourceCount(color, type));
            }
        }
        return state;
    }

    static List<Object> outsideTrade(GameSession game) {
        List<Object> state = new ArrayList<>();
        state.add(game.getSetupStep());
        state.add(game.getSetupRound());
        state.add(game.getTurnOrder());
        state.add(game.hasRolledThisTurn());
        state.add(game.getRobberStep());
        state.add(game.getFreeRoadsRemaining());
        state.add(game.getWinner());
        state.add(game.getLongestRoadHolder());
        state.add(game.getLargestArmyHolder());
        state.add(game.getDevelopmentCardsRemaining());
        state.add(game.getBoard().getStartingResourceNodes());
        addPlayersAndBank(game, state);
        addBoard(game, state);
        return state;
    }

    private static void addPlayersAndBank(GameSession game, List<Object> state) {
        if (game.getSetupStep() != SetupStep.COLORS) {
            state.add(game.getCurrentColor());
        }
        for (PlayerColor color : game.getTurnOrder()) {
            state.add(game.getVictoryPointCount(color));
            state.add(game.getPublicVictoryPointCount(color));
            state.add(game.getRoadsRemaining(color));
            state.add(game.getSettlementsRemaining(color));
            state.add(game.getCitiesRemaining(color));
            for (DevCardType type : DevCardType.values()) {
                state.add(game.getDevCardCount(color, type));
            }
        }
        for (ResourceCardType type : ResourceCardType.values()) {
            state.add(game.getBankResourceCount(type));
            if (game.getTurnOrder().contains(PlayerColor.ORANGE)) {
                state.add(game.getResourceCount(PlayerColor.ORANGE, type));
            }
        }
    }

    private static void addBoard(GameSession game, List<Object> state) {
        for (Node node : game.getBoard().getNodes()) {
            state.add(node.getBuildingType());
            state.add(node.getBuildingColor());
        }
        for (Edge edge : game.getBoard().getEdges()) {
            state.add(edge.getRoadColor());
        }
        state.add(game.getBoard().getRobberTileId());
    }

    private static GameSession create(int count, SetupMode mode, int total) {
        GameSession game = new GameSession(count, mode, new Random(7), new FixedDice(total));
        game.rollForStartingOrder();
        for (PlayerColor color : List.of(PlayerColor.WHITE, PlayerColor.BLUE, PlayerColor.ORANGE, PlayerColor.RED)
                .subList(0, count)) {
            game.pickColor(color);
        }
        return game;
    }

    private static void prepareHands(GameSession game) {
        for (PlayerColor color : game.getTurnOrder()) {
            for (ResourceCardType type : ResourceCardType.values()) {
                setResource(game, color, type, 0);
            }
        }
        setResource(game, PlayerColor.WHITE, ResourceCardType.BRICK, 2);
        setResource(game, PlayerColor.WHITE, ResourceCardType.WOOL, 1);
        setResource(game, PlayerColor.BLUE, ResourceCardType.LUMBER, 2);
        setResource(game, PlayerColor.BLUE, ResourceCardType.GRAIN, 1);
        setResource(game, PlayerColor.ORANGE, ResourceCardType.ORE, 1);
    }

    // As in GameSessionTest, change real Player collaborators to exercise acceptance-time revalidation.
    private static Player player(GameSession game, PlayerColor color) {
        try {
            var field = GameSession.class.getDeclaredField("players");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            Map<PlayerColor, Player> players = (Map<PlayerColor, Player>) field.get(game);
            return players.get(color);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private static final class FixedDice extends Dice {
        private final int total;

        private FixedDice(int total) {
            super(new Random(0));
            this.total = total;
        }

        @Override
        public DiceRoll roll() {
            int first = Math.min(6, total - 1);
            return new DiceRoll(first, total - first);
        }
    }
}
