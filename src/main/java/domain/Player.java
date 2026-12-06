package domain;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;

public class Player {
    private static final int STARTING_SETTLEMENTS = 2;
    private static final int STARTING_ROADS = 2;
    private static final int MAX_SETTLEMENTS = 5;
    private static final int MAX_CITIES = 4;
    private static final int MAX_ROADS = 15;
    private static final int CITY_VICTORY_POINTS = 2;

    private final PlayerColor color;
    private int settlementsPlaced;
    private int citiesPlaced;
    private int roadsPlaced;
    private final Map<ResourceCardType, Integer> resources = new EnumMap<>(ResourceCardType.class);
    private final Map<DevCardType, Integer> playableDevCards = new EnumMap<>(DevCardType.class);
    private final Map<DevCardType, Integer> newDevCards = new EnumMap<>(DevCardType.class);
    private int knightsPlayed;
    private boolean playedDevCardThisTurn;

    public Player(PlayerColor color) {
        this(color, STARTING_SETTLEMENTS, STARTING_ROADS);
    }

    private Player(PlayerColor color, int settlements, int roads) {
        if (color == null) {
            throw new IllegalArgumentException("Player color is required");
        }
        this.color = color;
        settlementsPlaced = settlements;
        roadsPlaced = roads;
    }

    public static Player forManualSetup(PlayerColor color) {
        return new Player(color, 0, 0);
    }

    public void placeSettlementPiece() {
        if (settlementsPlaced == MAX_SETTLEMENTS) {
            throw new IllegalStateException(
                    "Player " + color + " has no settlements left to place (max " + MAX_SETTLEMENTS + ")");
        }
        settlementsPlaced++;
    }

    public void placeCityPiece() {
        if (citiesPlaced == MAX_CITIES) {
            throw new IllegalStateException(
                    "Player " + color + " has no cities left to place (max " + MAX_CITIES + ")");
        }
        if (settlementsPlaced == 0) {
            throw new IllegalStateException("Player " + color + " has no settlement to upgrade to a city");
        }
        citiesPlaced++;
        settlementsPlaced--;
    }

    public void placeRoadPiece() {
        if (roadsPlaced == MAX_ROADS) {
            throw new IllegalStateException(
                    "Player " + color + " has no roads left to place (max " + MAX_ROADS + ")");
        }
        roadsPlaced++;
    }

    public void collectResource(ResourceCardType type, int amount) {
        ResourceArguments.requireType(type);
        ResourceArguments.requirePositiveAmount(amount);
        resources.merge(type, amount, Integer::sum);
    }

    public void useResource(ResourceCardType type, int amount) {
        ResourceArguments.requireType(type);
        ResourceArguments.requirePositiveAmount(amount);
        int count = countOf(type);
        if (count < amount) {
            throw new IllegalStateException(
                    "Player " + color + " has " + count + " " + type + " but tried to use " + amount);
        }
        resources.put(type, count - amount);
    }

    public void collectDevCard(DevCardType type) {
        requireDevCardType(type);
        newDevCards.merge(type, 1, Integer::sum);
    }

    public void useDevCard(DevCardType type) {
        requirePlayable(type);
        playableDevCards.merge(type, -1, Integer::sum);
        playedDevCardThisTurn = true;
        if (type == DevCardType.KNIGHT) {
            knightsPlayed++;
        }
    }

    public void endTurn() {
        newDevCards.forEach((type, count) -> playableDevCards.merge(type, count, Integer::sum));
        newDevCards.clear();
        playedDevCardThisTurn = false;
    }

    public int getDevCardCount(DevCardType type) {
        requireDevCardType(type);
        return playableDevCards.getOrDefault(type, 0) + newDevCards.getOrDefault(type, 0);
    }

    public int getKnightsPlayed() {
        return knightsPlayed;
    }

    public int getPlayableDevCardCount(DevCardType type) {
        requireDevCardType(type);
        if (type == DevCardType.VICTORY_POINT || playedDevCardThisTurn) {
            return 0;
        }
        return playableDevCards.getOrDefault(type, 0);
    }

    public int getVictoryPointCount() {
        return getPublicVictoryPointCount() + getDevCardCount(DevCardType.VICTORY_POINT);
    }

    public int getPublicVictoryPointCount() {
        return settlementsPlaced + citiesPlaced * CITY_VICTORY_POINTS;
    }

    public PlayerColor getColor() {
        return color;
    }

    public int getSettlementsRemaining() {
        return MAX_SETTLEMENTS - settlementsPlaced;
    }

    public int getCitiesRemaining() {
        return MAX_CITIES - citiesPlaced;
    }

    public int getRoadsRemaining() {
        return MAX_ROADS - roadsPlaced;
    }

    public ResourceCardType loseRandomResource(Random random) {
        if (random == null) {
            throw new IllegalArgumentException("Random is required to pick a card");
        }
        int total = getTotalResourceCount();
        if (total == 0) {
            throw new IllegalStateException("Player " + color + " has no resource cards to lose");
        }
        int cardIndex = random.nextInt(total);
        ResourceCardType[] types = ResourceCardType.values();
        int typeIndex = 0;
        while (cardIndex >= countOf(types[typeIndex])) {
            cardIndex -= countOf(types[typeIndex]);
            typeIndex++;
        }
        resources.put(types[typeIndex], countOf(types[typeIndex]) - 1);
        return types[typeIndex];
    }

    public int getResourceCount(ResourceCardType type) {
        ResourceArguments.requireType(type);
        return countOf(type);
    }

    public int getTotalResourceCount() {
        int total = 0;
        for (int count : resources.values()) {
            total += count;
        }
        return total;
    }

    private void requirePlayable(DevCardType type) {
        requireDevCardType(type);
        if (type == DevCardType.VICTORY_POINT) {
            throw new IllegalArgumentException("Victory Point cards are never played; they count while held");
        }
        if (playedDevCardThisTurn) {
            throw new IllegalStateException("Player " + color + " has already played a development card this turn");
        }
        if (playableDevCards.getOrDefault(type, 0) == 0) {
            throw noPlayableCopy(type);
        }
    }

    private IllegalStateException noPlayableCopy(DevCardType type) {
        if (newDevCards.containsKey(type)) {
            return new IllegalStateException(
                    "Player " + color + " cannot play a " + type + " on the turn it was bought");
        }
        return new IllegalStateException("Player " + color + " has no " + type + " to play");
    }

    private static void requireDevCardType(DevCardType type) {
        if (type == null) {
            throw new IllegalArgumentException("Development card type is required");
        }
    }

    private int countOf(ResourceCardType type) {
        return resources.getOrDefault(type, 0);
    }
}
