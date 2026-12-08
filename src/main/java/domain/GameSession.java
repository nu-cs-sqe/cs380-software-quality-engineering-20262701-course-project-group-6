package domain;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

public class GameSession {
    private static final int MIN_PLAYERS = 3;
    private static final int MAX_PLAYERS = 4;
    private static final int SETUP_ROUNDS = 2;
    private static final int ROBBER_ROLL = 7;
    private static final int SAFE_HAND_SIZE = 7;
    private static final int ROAD_BUILDING_ROADS = 2;
    private static final Map<ResourceCardType, Integer> DEVELOPMENT_CARD_COST =
            Map.of(ResourceCardType.ORE, 1, ResourceCardType.WOOL, 1, ResourceCardType.GRAIN, 1);
    private static final int MIN_LONGEST_ROAD = 5;
    private static final int MIN_LARGEST_ARMY = 3;
    private static final int SPECIAL_CARD_POINTS = 2;
    private static final int WINNING_VICTORY_POINTS = 10;
    private static final Map<ResourceCardType, Integer> ROAD_COST =
            Map.of(ResourceCardType.BRICK, 1, ResourceCardType.LUMBER, 1);
    private static final Map<ResourceCardType, Integer> SETTLEMENT_COST = Map.of(ResourceCardType.BRICK, 1,
            ResourceCardType.LUMBER, 1, ResourceCardType.WOOL, 1, ResourceCardType.GRAIN, 1);
    private static final Map<ResourceCardType, Integer> CITY_COST =
            Map.of(ResourceCardType.ORE, 3, ResourceCardType.GRAIN, 2);

    private final Bank bank;
    private final GameBoard board;
    private final StartingRollOff rollOff;
    private final Dice dice;
    private final Random random;
    private final int playerCount;
    private final SetupMode setupMode;
    private int setupPairsPlaced;
    private OptionalInt setupSettlement = OptionalInt.empty();
    private List<Integer> pickOrder = List.of();
    private final Map<PlayerColor, Player> players = new LinkedHashMap<>();
    private int currentTurnIndex;
    private boolean rolledThisTurn;
    private RobberStep robberStep = RobberStep.NONE;
    private final Map<PlayerColor, Integer> discardsOwed = new LinkedHashMap<>();
    private Set<PlayerColor> stealTargets = Set.of();
    private int freeRoadsRemaining;
    private Optional<PlayerColor> longestRoadHolder = Optional.empty();
    private Optional<PlayerColor> largestArmyHolder = Optional.empty();
    private PlayerColor winner;
    private Optional<TradeOffer> pendingTrade = Optional.empty();

    public GameSession(int playerCount, Random random) {
        this(playerCount, random, diceFor(random));
    }

    public GameSession(int playerCount, Random random, Dice dice) {
        this(playerCount, SetupMode.BEGINNER, random, dice);
    }

    public GameSession(int playerCount, SetupMode setupMode, Random random) {
        this(playerCount, setupMode, random, diceFor(random));
    }

    public GameSession(int playerCount, SetupMode setupMode, Random random, Dice dice) {
        requireSessionArguments(playerCount, setupMode, random, dice);
        bank = new Bank(random);
        rollOff = new StartingRollOff(random);
        this.dice = dice;
        this.random = random;
        this.playerCount = playerCount;
        this.setupMode = setupMode;
        board = createBoard(playerCount, setupMode);
    }

    public List<Integer> rollForStartingOrder() {
        if (!pickOrder.isEmpty()) {
            throw new IllegalStateException("The starting order was already rolled");
        }
        pickOrder = rollOff.rollOrder(playerCount);
        return List.copyOf(pickOrder);
    }

    public List<Map<Integer, DiceRoll>> getStartingRolls() {
        return rollOff.getRounds();
    }

    public int getSeatToPick() {
        requirePicking();
        return pickOrder.get(players.size());
    }

    public void pickColor(PlayerColor color) {
        requireColor(color);
        requirePicking();
        if (!isColorInPlay(color)) {
            throw new IllegalStateException(color + " is not in play");
        }
        if (players.containsKey(color)) {
            throw new IllegalStateException(color + " is already taken");
        }
        Player player = createPlayer(color);
        players.put(color, player);
    }

    public SetupMode getSetupMode() {
        return setupMode;
    }

    public SetupStep getSetupStep() {
        if (players.size() < playerCount) {
            return SetupStep.COLORS;
        }
        if (setupMode == SetupMode.BEGINNER || setupPairsPlaced == SETUP_ROUNDS * playerCount) {
            return SetupStep.COMPLETE;
        }
        return setupSettlement.isPresent() ? SetupStep.ROAD : SetupStep.SETTLEMENT;
    }

    public int getSetupRound() {
        switch (getSetupStep()) {
            case SETTLEMENT:
            case ROAD:
                return setupPairsPlaced / playerCount + 1;
            default:
                return 0;
        }
    }

    public Set<Integer> getSetupSettlementSpots() {
        return getSetupStep() == SetupStep.SETTLEMENT ? board.getSetupSettlementSpots() : Set.of();
    }

    public Set<Integer> getSetupRoadSpots() {
        return setupSettlement.isPresent() ? board.getSetupRoadSpots(setupSettlement.getAsInt()) : Set.of();
    }

    public void placeSetupSettlement(PlayerColor color, int nodeId) {
        requireSetupPlayer(color, SetupStep.SETTLEMENT);
        board.placeSetupSettlement(nodeId, color);
        players.get(color).placeSettlementPiece();
        if (getSetupRound() == SETUP_ROUNDS) {
            payStartingResources(players.get(color), color);
        }
        setupSettlement = OptionalInt.of(nodeId);
    }

    public void placeSetupRoad(PlayerColor color, int edgeId) {
        requireSetupPlayer(color, SetupStep.ROAD);
        board.placeSetupRoad(edgeId, setupSettlement.getAsInt(), color);
        players.get(color).placeRoadPiece();
        setupSettlement = OptionalInt.empty();
        setupPairsPlaced++;
    }

    public List<PlayerColor> getTurnOrder() {
        return List.copyOf(players.keySet());
    }

    public PlayerColor getCurrentColor() {
        requireColorsPicked();
        int index = currentTurnIndex;
        if (getSetupStep() != SetupStep.COMPLETE) {
            index = Math.min(setupPairsPlaced, SETUP_ROUNDS * playerCount - setupPairsPlaced - 1);
        }
        return getTurnOrder().get(index);
    }

    public Optional<PlayerColor> getLongestRoadHolder() {
        return longestRoadHolder;
    }

    public Optional<PlayerColor> getLargestArmyHolder() {
        return largestArmyHolder;
    }

    public Optional<PlayerColor> getWinner() {
        return Optional.ofNullable(winner);
    }

    public DiceRoll rollDice() {
        requireGameNotOver();
        if (rolledThisTurn) {
            throw new IllegalStateException(getCurrentColor() + " already rolled this turn");
        }
        requireNoPendingAction("rolling");
        rolledThisTurn = true;
        DiceRoll roll = dice.roll();
        if (roll.getTotal() == ROBBER_ROLL) {
            startRobber();
        }
        payProduction(roll.getTotal());
        return roll;
    }

    public void endTurn() {
        requireGameNotOver();
        if (!rolledThisTurn) {
            throw new IllegalStateException(getCurrentColor() + " must roll before ending the turn");
        }
        requireNoPendingAction("ending the turn");
        players.get(getCurrentColor()).endTurn();
        rolledThisTurn = false;
        currentTurnIndex = (currentTurnIndex + 1) % playerCount;
        checkWinner(getCurrentColor());
    }

    public DevCardType buyDevelopmentCard() {
        requireGameNotOver();
        Player player = playerWhoRolled("buying a development card");
        requireAffordable(player, DEVELOPMENT_CARD_COST, "development card");
        DevCardType card = bank.withdrawDevelopmentCard();
        payCost(player, DEVELOPMENT_CARD_COST);
        player.collectDevCard(card);
        checkWinner(getCurrentColor());
        return card;
    }

    public void playKnight() {
        requireGameNotOver();
        playerReadyForCard().useDevCard(DevCardType.KNIGHT);
        robberStep = RobberStep.MOVE;
        recalculateLargestArmy();
        checkWinner(getCurrentColor());
    }

    public void playRoadBuilding() {
        requireGameNotOver();
        Player player = playerReadyForCard();
        player.useDevCard(DevCardType.ROAD_BUILDING);
        freeRoadsRemaining = Math.min(ROAD_BUILDING_ROADS, player.getRoadsRemaining());
        finishFreeRoadsIfBlocked();
    }

    public void placeFreeRoad(int edgeId) {
        requireGameNotOver();
        if (freeRoadsRemaining == 0) {
            throw new IllegalStateException("There are no free roads left to place");
        }
        Player player = players.get(getCurrentColor());
        if (!board.getRoadSpots(player.getColor()).contains(edgeId)) {
            throw new IllegalStateException("Edge " + edgeId + " is not a legal free road spot");
        }
        player.placeRoadPiece();
        board.buildRoad(edgeId, player.getColor());
        freeRoadsRemaining--;
        finishFreeRoadsIfBlocked();
        recalculateLongestRoad();
        checkWinner(getCurrentColor());
    }

    public int getFreeRoadsRemaining() {
        return freeRoadsRemaining;
    }

    private void finishFreeRoadsIfBlocked() {
        if (board.getRoadSpots(getCurrentColor()).isEmpty()) {
            freeRoadsRemaining = 0;
        }
    }

    public int getKnightsPlayed(PlayerColor color) {
        return playerFor(color).getKnightsPlayed();
    }

    public void playYearOfPlenty(ResourceCardType first, ResourceCardType second) {
        requireGameNotOver();
        Player player = playerReadyForCard();
        ResourceArguments.requireType(first);
        ResourceArguments.requireType(second);
        Map<ResourceCardType, Integer> requested = new EnumMap<>(ResourceCardType.class);
        requested.merge(first, 1, Integer::sum);
        requested.merge(second, 1, Integer::sum);
        requested.forEach((type, amount) -> {
            if (bank.getResourceCount(type) < amount) {
                throw new IllegalStateException("The bank cannot supply " + amount + " " + type);
            }
        });
        player.useDevCard(DevCardType.YEAR_OF_PLENTY);
        requested.forEach((type, amount) -> {
            bank.withdrawResource(type, amount);
            player.collectResource(type, amount);
        });
    }

    public void playMonopoly(ResourceCardType type) {
        requireGameNotOver();
        Player player = playerReadyForCard();
        ResourceArguments.requireType(type);
        player.useDevCard(DevCardType.MONOPOLY);
        for (Player opponent : players.values()) {
            if (opponent != player) {
                transferAll(opponent, player, type);
            }
        }
    }

    private void transferAll(Player from, Player to, ResourceCardType type) {
        int amount = from.getResourceCount(type);
        if (amount > 0) {
            transferResources(from, to, Map.of(type, amount));
        }
    }

    /**
     * Proposes terms without moving cards; other turn commands wait for the offer to close.
     * @throws IllegalArgumentException if a player or the resource terms are invalid
     * @throws IllegalStateException if trading is unavailable, the actor is inactive, or cannot pay
     */
    public void offerTrade(PlayerColor from, PlayerColor partner, Map<ResourceCardType, Integer> offered,
            Map<ResourceCardType, Integer> requested) {
        requireGameNotOver();
        Player player = playerWhoRolled("offering a trade");
        requireTradeActor(from, getCurrentColor());
        playerFor(partner);
        TradeOffer offer = new TradeOffer(from, partner, offered, requested);
        requireAffordable(player, offer.getOfferedResources(), "trade");
        pendingTrade = Optional.of(offer);
    }

    /**
     * Exchanges this exact pending proposal once, after checking both complete hands.
     * @throws IllegalArgumentException if the partner or offer is null
     * @throws IllegalStateException if trading is unavailable, unauthorized, closed, or unaffordable
     */
    public void acceptTrade(PlayerColor partner, TradeOffer offer) {
        requireGameNotOver();
        requireRolled("accepting a trade");
        requireResolvedEffects("accepting a trade");
        requirePendingTrade(offer);
        requireTradeActor(partner, offer.getTradingPartner());
        Player from = playerFor(offer.getOfferingPlayer());
        Player to = playerFor(partner);
        requireAffordable(from, offer.getOfferedResources(), "trade");
        requireAffordable(to, offer.getRequestedResources(), "trade");
        transferResources(from, to, offer.getOfferedResources());
        transferResources(to, from, offer.getRequestedResources());
        pendingTrade = Optional.empty();
    }

    /**
     * Lets the selected partner close this exact proposal without moving cards.
     * @throws IllegalArgumentException if the actor or offer is null
     * @throws IllegalStateException if the actor is unauthorized or the offer is no longer pending
     */
    public void declineTrade(PlayerColor actor, TradeOffer offer) {
        requirePendingTrade(offer);
        requireTradeActor(actor, offer.getTradingPartner());
        pendingTrade = Optional.empty();
    }

    /**
     * Lets the offering player close this exact proposal, including after a rejected acceptance.
     * @throws IllegalArgumentException if the actor or offer is null
     * @throws IllegalStateException if the actor is unauthorized or the offer is no longer pending
     */
    public void cancelTrade(PlayerColor actor, TradeOffer offer) {
        requirePendingTrade(offer);
        requireTradeActor(actor, offer.getOfferingPlayer());
        pendingTrade = Optional.empty();
    }

    /** Returns the exact pending instance to retain when responding, or empty when there is no offer. */
    public Optional<TradeOffer> getPendingTrade() {
        return pendingTrade;
    }

    public int getDevelopmentCardsRemaining() {
        return bank.getDevelopmentCardsRemaining();
    }

    public int getDevCardCount(PlayerColor color, DevCardType type) {
        return playerFor(color).getDevCardCount(type);
    }

    public int getPlayableDevCardCount(DevCardType type) {
        return players.get(getCurrentColor()).getPlayableDevCardCount(type);
    }

    public boolean hasRolledThisTurn() {
        return rolledThisTurn;
    }

    public void buildRoad(int edgeId) {
        requireGameNotOver();
        Player player = playerWhoRolled("building");
        if (!board.getRoadSpots(player.getColor()).contains(edgeId)) {
            throw new IllegalStateException(
                    "Edge " + edgeId + " is not a legal spot for a " + player.getColor() + " road");
        }
        takePieceAndPay(player, ROAD_COST, "road", player::placeRoadPiece);
        board.buildRoad(edgeId, player.getColor());
        recalculateLongestRoad();
        checkWinner(getCurrentColor());
    }

    public void buildSettlement(int nodeId) {
        requireGameNotOver();
        Player player = playerWhoRolled("building");
        if (!board.getSettlementSpots(player.getColor()).contains(nodeId)) {
            throw new IllegalStateException(
                    "Node " + nodeId + " is not a legal spot for a " + player.getColor() + " settlement");
        }
        takePieceAndPay(player, SETTLEMENT_COST, "settlement", player::placeSettlementPiece);
        board.buildSettlement(nodeId, player.getColor());
        recalculateLongestRoad();
        checkWinner(getCurrentColor());
    }

    public void buildCity(int nodeId) {
        requireGameNotOver();
        Player player = playerWhoRolled("building");
        if (!board.getCitySpots(player.getColor()).contains(nodeId)) {
            throw new IllegalStateException(
                    "Node " + nodeId + " is not a legal spot for a " + player.getColor() + " city");
        }
        takePieceAndPay(player, CITY_COST, "city", player::placeCityPiece);
        board.buildCity(nodeId, player.getColor());
        checkWinner(getCurrentColor());
    }

    public void discard(PlayerColor color, Map<ResourceCardType, Integer> cards) {
        requireGameNotOver();
        if (cards == null) {
            throw new IllegalArgumentException("Cards to discard are required");
        }
        Player player = playerFor(color);
        requireDiscard(player, cards);
        cards.forEach((type, amount) -> {
            player.useResource(type, amount);
            bank.depositResource(type, amount);
        });
        discardsOwed.remove(color);
        if (discardsOwed.isEmpty()) {
            robberStep = RobberStep.MOVE;
        }
    }

    public void moveRobber(int tileId) {
        requireGameNotOver();
        if (robberStep == RobberStep.DISCARD) {
            throw new IllegalStateException("Players must discard before the robber moves");
        }
        if (robberStep != RobberStep.MOVE) {
            throw new IllegalStateException("There is no robber to move");
        }
        board.moveRobber(tileId);
        PlayerColor roller = getCurrentColor();
        stealTargets = board.getColorsNextTo(tileId).stream()
                .filter(color -> color != roller)
                .filter(color -> players.get(color).getTotalResourceCount() > 0)
                .collect(Collectors.toUnmodifiableSet());
        robberStep = stealTargets.isEmpty() ? RobberStep.NONE : RobberStep.STEAL;
    }

    public void steal(PlayerColor color) {
        requireColor(color);
        requireGameNotOver();
        if (robberStep != RobberStep.STEAL) {
            throw new IllegalStateException("There is nobody to steal from");
        }
        if (!stealTargets.contains(color)) {
            throw new IllegalStateException(color + " cannot be robbed");
        }
        ResourceCardType card = players.get(color).loseRandomResource(random);
        players.get(getCurrentColor()).collectResource(card, 1);
        stealTargets = Set.of();
        robberStep = RobberStep.NONE;
    }

    public void trade(HarborType harborType, ResourceCardType giveResource, ResourceCardType receiveResource) {
        requireGameNotOver();
        Player player = playerWhoRolled("trading");
        validateTradeArguments(harborType, giveResource, receiveResource);
        int giveAmount = requiredGiveAmount(harborType, giveResource, player.getColor());
        validateTradeAvailability(player, giveResource, giveAmount, receiveResource);
        player.useResource(giveResource, giveAmount);
        bank.depositResource(giveResource, giveAmount);
        bank.withdrawResource(receiveResource, 1);
        player.collectResource(receiveResource, 1);
    }

    public Set<PlayerColor> getStealTargets() {
        return Set.copyOf(stealTargets);
    }

    public RobberStep getRobberStep() {
        return robberStep;
    }

    public Map<PlayerColor, Integer> getDiscardsOwed() {
        return Map.copyOf(discardsOwed);
    }

    public List<PlayerColor> getAvailableColors() {
        return Arrays.stream(PlayerColor.values())
                .filter(this::isColorInPlay)
                .filter(color -> !players.containsKey(color))
                .collect(Collectors.toUnmodifiableList());
    }

    public int getResourceCount(PlayerColor color, ResourceCardType type) {
        return playerFor(color).getResourceCount(type);
    }

    public int getRoadsRemaining(PlayerColor color) {
        return playerFor(color).getRoadsRemaining();
    }

    public int getSettlementsRemaining(PlayerColor color) {
        return playerFor(color).getSettlementsRemaining();
    }

    public int getCitiesRemaining(PlayerColor color) {
        return playerFor(color).getCitiesRemaining();
    }

    public int getVictoryPointCount(PlayerColor color) {
        int points = playerFor(color).getVictoryPointCount();
        points += specialCardPoints(color);
        return points;
    }

    public int getPublicVictoryPointCount(PlayerColor color) {
        int points = playerFor(color).getPublicVictoryPointCount();
        points += specialCardPoints(color);
        return points;
    }

    public int getBankResourceCount(ResourceCardType type) {
        return bank.getResourceCount(type);
    }

    public GameBoard getBoard() {
        return board;
    }

    Bank getBank() {
        return bank;
    }

    private static void requireSessionArguments(int playerCount, SetupMode setupMode, Random random, Dice dice) {
        if (playerCount < MIN_PLAYERS || playerCount > MAX_PLAYERS) {
            throw new IllegalArgumentException(
                    "A game needs " + MIN_PLAYERS + " or " + MAX_PLAYERS + " players (was " + playerCount + ")");
        }
        if (random == null) {
            throw new IllegalArgumentException("Random is required to start a game");
        }
        if (dice == null) {
            throw new IllegalArgumentException("Dice are required to start a game");
        }
        if (setupMode == null) {
            throw new IllegalArgumentException("Setup mode is required to start a game");
        }
    }

    private static GameBoard createBoard(int playerCount, SetupMode setupMode) {
        if (setupMode == SetupMode.MANUAL) {
            return new GameBoard(new BeginnerLayout());
        }
        BeginnerPlacements placements = playerCount == MIN_PLAYERS
                ? BeginnerPlacements.forThreePlayers()
                : BeginnerPlacements.forFourPlayers();
        return new GameBoard(new BeginnerLayout(), placements);
    }

    private static Dice diceFor(Random random) {
        return random == null ? null : new Dice(random);
    }

    private void requireSetupPlayer(PlayerColor color, SetupStep expected) {
        requireColor(color);
        if (getSetupStep() != expected) {
            throw new IllegalStateException("Expected setup step " + expected + " but was " + getSetupStep());
        }
        if (color != getCurrentColor()) {
            throw new IllegalStateException(color + " is not the current setup player");
        }
    }

    private boolean isColorInPlay(PlayerColor color) {
        return color != PlayerColor.RED || playerCount == MAX_PLAYERS;
    }

    private Player createPlayer(PlayerColor color) {
        if (setupMode == SetupMode.MANUAL) {
            return Player.forManualSetup(color);
        }
        Player player = new Player(color);
        payStartingResources(player, color);
        return player;
    }

    private void payStartingResources(Player player, PlayerColor color) {
        for (ResourceCardType type : board.getStartingResources(color)) {
            bank.withdrawResource(type, 1);
            player.collectResource(type, 1);
        }
    }

    private void requireDiscard(Player player, Map<ResourceCardType, Integer> cards) {
        PlayerColor color = player.getColor();
        if (!discardsOwed.containsKey(color)) {
            throw new IllegalStateException(color + " does not need to discard");
        }
        int owed = discardsOwed.get(color);
        int discarded = cards.values().stream().mapToInt(Integer::intValue).sum();
        if (discarded != owed) {
            throw new IllegalStateException(color + " must discard " + owed + " cards (was " + discarded + ")");
        }
        cards.forEach((type, amount) -> {
            if (amount < 1) {
                throw new IllegalArgumentException(
                        "Discard amounts must be at least 1 (was " + amount + " " + type + ")");
            }
            int held = player.getResourceCount(type);
            if (held < amount) {
                throw new IllegalStateException(
                        color + " has " + held + " " + type + " but tried to discard " + amount);
            }
        });
    }

    private void startRobber() {
        for (Player player : players.values()) {
            int cards = player.getTotalResourceCount();
            if (cards > SAFE_HAND_SIZE) {
                discardsOwed.put(player.getColor(), cards / 2);
            }
        }
        robberStep = discardsOwed.isEmpty() ? RobberStep.MOVE : RobberStep.DISCARD;
    }

    private void payProduction(int diceTotal) {
        board.getProduction(diceTotal).forEach((type, owed) -> bank.payProduction(type, owed)
                .forEach((color, amount) -> players.get(color).collectResource(type, amount)));
    }

    private Player playerWhoRolled(String action) {
        requireRolled(action);
        requireNoPendingAction(action);
        return players.get(getCurrentColor());
    }

    private Player playerReadyForCard() {
        requireNoPendingAction("playing a development card");
        return players.get(getCurrentColor());
    }

    private void requireNoPendingAction(String action) {
        if (pendingTrade.isPresent()) {
            throw new IllegalStateException(getCurrentColor() + " must close the player trade before " + action);
        }
        requireResolvedEffects(action);
    }

    private void requireRolled(String action) {
        if (!rolledThisTurn) {
            throw new IllegalStateException(getCurrentColor() + " must roll before " + action);
        }
    }

    private void requireResolvedEffects(String action) {
        if (robberStep != RobberStep.NONE) {
            throw new IllegalStateException(getCurrentColor() + " must finish with the robber before " + action);
        }
        if (freeRoadsRemaining > 0) {
            throw new IllegalStateException(getCurrentColor() + " must place the free roads before " + action);
        }
    }

    // Checks the cost, then takes the piece (Player throws if none are left), and only then moves the cards, so a
    // failed build changes nothing.
    private void takePieceAndPay(Player player, Map<ResourceCardType, Integer> cost, String piece, Runnable takePiece) {
        requireAffordable(player, cost, piece);
        takePiece.run();
        payCost(player, cost);
    }

    private void requireAffordable(Player player, Map<ResourceCardType, Integer> cost, String purchase) {
        boolean affordable = cost.entrySet().stream()
                .allMatch(entry -> player.getResourceCount(entry.getKey()) >= entry.getValue());
        if (!affordable) {
            throw new IllegalStateException(player.getColor() + " cannot afford a " + purchase);
        }
    }

    private void payCost(Player player, Map<ResourceCardType, Integer> cost) {
        cost.forEach((type, amount) -> {
            player.useResource(type, amount);
            bank.depositResource(type, amount);
        });
    }

    private Player playerFor(PlayerColor color) {
        requireColor(color);
        Player player = players.get(color);
        if (player == null) {
            throw new IllegalArgumentException("No player has picked " + color);
        }
        return player;
    }

    private static void requireColor(PlayerColor color) {
        if (color == null) {
            throw new IllegalArgumentException("Player color is required");
        }
    }

    private void requireColorsPicked() {
        if (players.size() < playerCount) {
            throw new IllegalStateException("Players are still picking colors");
        }
    }

    private void requirePlaying() {
        requireColorsPicked();
        if (getSetupStep() != SetupStep.COMPLETE) {
            throw new IllegalStateException("Finish manual setup before playing");
        }
    }

    private void requirePicking() {
        if (pickOrder.isEmpty() || players.size() == playerCount) {
            throw new IllegalStateException("Players are not picking colors");
        }
    }

    private void recalculateLargestArmy() {
        Map<PlayerColor, Integer> knightsByColor = new EnumMap<>(PlayerColor.class);
        for (Map.Entry<PlayerColor, Player> entry : players.entrySet()) {
            knightsByColor.put(entry.getKey(), entry.getValue().getKnightsPlayed());
        }
        largestArmyHolder = resolveHolder(largestArmyHolder, knightsByColor, MIN_LARGEST_ARMY);
    }

    private void recalculateLongestRoad() {
        Map<PlayerColor, Integer> roadLengths = new EnumMap<>(PlayerColor.class);
        for (PlayerColor color : players.keySet()) {
            roadLengths.put(color, board.getLongestRoadLength(color));
        }
        longestRoadHolder = resolveHolder(longestRoadHolder, roadLengths, MIN_LONGEST_ROAD);
    }

    private Optional<PlayerColor> resolveHolder(
            Optional<PlayerColor> currentHolder, Map<PlayerColor, Integer> scores, int minimum) {
        int maxScore = maxScore(scores);
        if (maxScore < minimum) {
            return Optional.empty();
        }
        List<PlayerColor> leaders = topScorers(scores, maxScore);
        if (currentHolder.filter(leaders::contains).isPresent()) {
            return currentHolder;
        }
        return leaders.size() == 1 ? Optional.of(leaders.get(0)) : Optional.empty();
    }

    private int maxScore(Map<PlayerColor, Integer> scores) {
        int max = 0;
        for (int score : scores.values()) {
            max = Math.max(max, score);
        }
        return max;
    }

    private List<PlayerColor> topScorers(Map<PlayerColor, Integer> scores, int targetScore) {
        return scores.entrySet().stream()
                .filter(entry -> entry.getValue() == targetScore)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private int specialCardPoints(PlayerColor color) {
        int points = 0;
        if (Optional.of(color).equals(longestRoadHolder)) {
            points += SPECIAL_CARD_POINTS;
        }
        if (Optional.of(color).equals(largestArmyHolder)) {
            points += SPECIAL_CARD_POINTS;
        }
        return points;
    }

    private void checkWinner(PlayerColor candidate) {
        if (getVictoryPointCount(candidate) >= WINNING_VICTORY_POINTS) {
            winner = candidate;
        }
    }

    private void requireGameNotOver() {
        requirePlaying();
        if (winner != null) {
            throw new IllegalStateException("Game is over; " + winner + " has already won");
        }
    }

    private void requireTradeActor(PlayerColor actor, PlayerColor expected) {
        requireColor(actor);
        if (actor != expected) {
            throw new IllegalStateException("Expected trading player " + expected + " but was " + actor);
        }
    }

    private void requirePendingTrade(TradeOffer offer) {
        if (offer == null) {
            throw new IllegalArgumentException("Trade offer is required");
        }
        if (!pendingTrade.equals(Optional.of(offer))) {
            throw new IllegalStateException("This player trade offer is no longer pending");
        }
    }

    private void transferResources(Player from, Player to, Map<ResourceCardType, Integer> resources) {
        resources.forEach((type, amount) -> {
            from.useResource(type, amount);
            to.collectResource(type, amount);
        });
    }

    private int requiredGiveAmount(HarborType harborType, ResourceCardType giveResource, PlayerColor color) {
        if (harborType != HarborType.NONE && !board.getHarbors(color).contains(harborType)) {
            throw new IllegalStateException(color + " does not have access to " + harborType);
        }
        if (!harborType.accepts(giveResource)) {
            throw new IllegalArgumentException(
                    harborType + " does not accept " + giveResource + " for trade");
        }
        return harborType.getTradeRate();
    }

    private void validateTradeAvailability(
            Player player,
            ResourceCardType giveResource,
            int giveAmount,
            ResourceCardType receiveResource) {
        int held = player.getResourceCount(giveResource);
        if (held < giveAmount) {
            throw new IllegalStateException(
                    player.getColor() + " has " + held + " " + giveResource + " but needs " + giveAmount);
        }
        if (bank.getResourceCount(receiveResource) <= 0) {
            throw new IllegalStateException("Bank has no " + receiveResource + " available to trade");
        }
    }

    private void validateTradeArguments(
            HarborType harborType, ResourceCardType giveResource, ResourceCardType receiveResource) {
        if (harborType == null) {
            throw new IllegalArgumentException("Harbor type is required");
        }
        if (giveResource == null) {
            throw new IllegalArgumentException("Give resource type is required");
        }
        if (receiveResource == null) {
            throw new IllegalArgumentException("Receive resource type is required");
        }
        if (giveResource == receiveResource) {
            throw new IllegalArgumentException(
                    "Cannot trade " + giveResource + " for the same resource");
        }
    }

}
