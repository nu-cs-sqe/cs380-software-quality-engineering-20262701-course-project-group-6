This folder should include the system design. It can be in the form of design diagrams or a textual description of what classes the system shall have and their relationships.

It is optional for the team to document the design in this folder. A popular alternative is to document the design in the Project Management Board.

## GUI Library: Java FX

# Catan: Game Design Document

## 1. Overview & Scope

This document specifies the software architecture, domain model, and class responsibilities for the **Game Setup Phase** of Catan.

The Game Setup Phase encompasses:
1. Initializing player identities, colors, and game configuration (3–4 players).
2. Generating and laying out the 19 hexagonal board tiles, resource types, and dice roll number tokens.
3. Establishing the game bank, resource card decks, and development card deck.
4. Initializing the beginner positions (Illustration A) or letting players place their starting pieces manually.
5. Handing off state to the turn manager ready for Player 1's first standard turn.

---

## 2. Core Domain Architecture

+-------------------+
|    GameSession    |
+-------------------+
|
+------------------------------+------------------------+
|                              |                        |
v                              |                        v
+---------------+              |                  +---------------+
|   GameBoard   |              |                  |      Bank     |
+---------------+              |                  +---------------+
|               |              |                            |
v               v              v                            v
+------+    +-------+         +----------+             +----------+
| Tile |<-->| Node  |         |  Player  |             |   Deck   |
+------+    +-------+         +----------+             +----------+
                |                   |                        |
                v                   v                        v
            +------+          +-----------+             +----------+
            | Edge |          | Inventory |------------>| CardType |
            +------+          +-----------+             +----------+

---

## 3. Class Specifications

### 3.1 GameSession (Orchestrator & Turn Controller)
Runs one game: sets up the bank and the beginner board (Story 1), lets the players roll for starting order and pick
colors (Story 2), and then runs turns, resource production, building, and the robber (Stories 3–5).
Story 6 adds development-card purchases and effects. Story 7 tracks awards and winning. Story 8 adds manual setup.
Story 10 adds negotiated resource exchanges between the current player and one partner.

* **Responsibilities:**
  * Accept only 3 or 4 players. Create the `Bank` and a fixed-layout `GameBoard`. Beginner mode applies
    `BeginnerPlacements`; manual mode leaves the nodes and edges empty. Red is unavailable with 3 players.
  * Run the roll for starting order through `StartingRollOff`: each seat rolls 2 dice, highest picks first, ties
    re-roll among themselves (house rule, Story 2).
  * Let each seat, in roll order, pick one of the colors still available. Picking creates that color's `Player`
    (Players are identified only by color, team decision 11/01). Beginner mode pays resources from that color's
    starred settlement. Manual mode creates a player with full supplies and pays nothing when a color is picked.
  * Once every seat has picked, the pick order becomes the turn order for the whole game (house rule).
  * Track which color holds Longest Road and Largest Army (Ryan's suggestion on #26), so `Player` does not
    need to know about them.
* **Key Fields:**
  * `private final Bank bank`
  * `private final GameBoard board`
  * `private final StartingRollOff rollOff`
  * `private final int playerCount`
  * `private List<Integer> pickOrder` (seat numbers 1..playerCount, empty until rolled)
  * `private final Map<PlayerColor, Player> players` (insertion order = pick order = turn order)
  * `private int currentTurnIndex` (place of the current player in the turn order)
  * `private final Dice dice` (same `Random`)
  * `private boolean rolledThisTurn`
  * `private final SetupMode setupMode` (`BEGINNER` or `MANUAL`)
  * `private int setupPairsPlaced` (0 through twice the player count)
  * `private OptionalInt setupSettlement` (the settlement waiting for its attached road)
  * `private Optional<TradeOffer> pendingTrade` (one immutable proposal awaiting a partner response)
* **Key Methods:**
  * `public GameSession(int playerCount, Random random)`: `IllegalArgumentException` unless `playerCount` is 3 or 4,
    or if `random` is `null`. The same `Random` shuffles the deck and rolls the dice, so tests can stub it.
  * `public GameSession(int playerCount, SetupMode setupMode, Random random)`: explicit mode selection. Existing
    constructors still select beginner mode. The four-argument `(playerCount, setupMode, random, dice)` constructor
    also permits injected dice. Null mode/random/dice and invalid player counts are rejected.
  * `public List<Integer> rollForStartingOrder()`: rolls once and returns the seats in pick order;
    `IllegalStateException` if already rolled.
  * `public int getSeatToPick()`: the seat whose turn it is to pick; `IllegalStateException` before the roll or after
    everyone has picked.
  * `public List<PlayerColor> getAvailableColors()`: colors in play that nobody has picked yet.
  * `public void pickColor(PlayerColor color)`: `IllegalArgumentException` for `null`; `IllegalStateException` if it
    is not time to pick, the color is already taken, or the color is not in play (red with 3 players).
  * `public List<PlayerColor> getTurnOrder()`: colors in pick order (the full turn order once everyone has picked).
  * `public PlayerColor getCurrentColor()`: the active setup player or normal turn player;
    `IllegalStateException` while players are still picking.
  * `getSetupMode()`, `getSetupStep()`, `getSetupRound()`: mode, `COLORS`/`SETTLEMENT`/`ROAD`/`COMPLETE`, and round
    1 or 2 during manual placement (0 otherwise). The color step also covers the initial roll-off.
  * `getSetupSettlementSpots()`, `getSetupRoadSpots()`: legal locations for the current step, empty otherwise.
  * `placeSetupSettlement(PlayerColor color, int nodeId)`, `placeSetupRoad(PlayerColor color, int edgeId)`:
    validate the actor and step, then place without payment. Only the second settlement pays resources, once,
    immediately. A rejected placement leaves the board, supplies, resources, current player and pending step intact.
  * `public int getResourceCount(PlayerColor color, ResourceCardType type)`,
    `public int getVictoryPointCount(PlayerColor color)`: for the UI; `IllegalArgumentException` if no player has
    that color.
  * `public int getBankResourceCount(ResourceCardType type)`: for the UI and for Story 2 criterion 6.
  * `public DiceRoll rollDice()` (Story 3): the current player rolls 2 dice, once per turn; returns both faces and the
    total for the UI. `IllegalStateException` while players are still picking, manual setup is pending, or this
    player already rolled. A 7 never pays out (robber, Story 4).
  * `public void endTurn()` (Story 3): only after rolling; passes the turn to the next color in turn order, wrapping
    after the last one. `IllegalStateException` while players are still picking or if this player has not rolled.
    Story 6 also calls `Player.endTurn()` to mature new cards and reset the play limit. Pending robber or free-road
    actions and any player trade offer must finish before ending the turn.
  * `public DevCardType buyDevelopmentCard()` (Story 6): after rolling and resolving pending actions, pay one ore,
    wool, and grain to the bank and receive the deck's top card. Unaffordable/empty-deck purchases change nothing.
  * `public void playKnight()`: consume a playable Knight and enter the robber's MOVE step directly, without
    discards. Uses the existing move/steal rules and increments the player's army count.
  * `public void playRoadBuilding()`, `placeFreeRoad(int edgeId)`, `getFreeRoadsRemaining()`: consume the card and
    place up to two legal roads without resource payment. Cap placements at the player's remaining pieces; expire
    unused placements when no legal edge remains. Roll, end, paid building/purchase, and other cards are blocked
    while placements remain. Zero pieces or legal spots completes the effect immediately.
  * `public void playYearOfPlenty(ResourceCardType first, ResourceCardType second)`: validate the entire bank
    request before consuming the card or transferring resources. Equal choices require two cards of that type.
  * `public void playMonopoly(ResourceCardType type)`: consume the card and transfer all opponents' cards of that
    type to the current player. The bank and the current player's existing cards are unchanged.
  * `getDevelopmentCardsRemaining()`, `getDevCardCount(color, type)`, `getPlayableDevCardCount(type)`,
    `getKnightsPlayed(color)`, and `hasRolledThisTurn()` supply UI state. Card effects work before or after rolling;
    `Player` enforces card age and one play per turn. Played cards never return to the deck.
  * `getPublicVictoryPointCount(color)` excludes hidden Victory Point cards. `getVictoryPointCount(color)`
    includes them immediately, for the private hand and the later win check.

  * `public void offerTrade(PlayerColor from, PlayerColor partner, Map<ResourceCardType, Integer> offered,
    Map<ResourceCardType, Integer> requested)`: current player only, after rolling and resolving required actions.
    Validates players, terms and the offering hand, then stores an offer without moving cards.
  * `public Optional<TradeOffer> getPendingTrade()`: the immutable pending proposal, or empty when none exists.
  * `public void acceptTrade(PlayerColor partner, TradeOffer offer)`: selected partner only, using the exact pending
    identity. Rechecks turn eligibility and both complete hands before either transfer; closes a successful offer.
  * `public void declineTrade(PlayerColor actor, TradeOffer offer)`: selected partner closes the offer with no transfer.
  * `public void cancelTrade(PlayerColor actor, TradeOffer offer)`: offering player closes it with no transfer.
    Closing is still possible after an unaffordable acceptance. Every closed identity becomes unusable.

* **`TradeOffer`:** immutable players and two resource maps for one proposal. Different instances represent separate
  offers, even with identical terms. `getOfferingPlayer()`, `getTradingPartner()`, `getOfferedResources()` and
  `getRequestedResources()` expose the exact terms using defensive immutable map copies. The four-argument
  constructor rejects null/same players, null/empty maps, null entries, nonpositive quantities, and types appearing
  on both sides. Integer quantities and `ResourceCardType` exclude fractional and development-card offers.
  Maps are never summed, including for very large quantities; `GameSession` compares each count with actual holdings.

* **`StartingRollOff`:** rolls for starting order with an injected `Random`, through `Dice`.
  * `public StartingRollOff(Random random)`: `IllegalArgumentException` if `random` is `null`.
  * `public List<Integer> rollOrder(int seatCount)`: seats `1..seatCount`, highest roll first. Seats that tie roll
    again among themselves (repeating until the tie is broken) and keep their place relative to everyone else.
    `IllegalArgumentException` if `seatCount` is below 2.

* **`Dice`:** two six-sided dice with an injected `Random` (each die is `nextInt(6) + 1`).
  * `public Dice(Random random)`: `IllegalArgumentException` if `random` is `null`.
  * `public DiceRoll roll()`: both faces and their total (2 to 12), so the UI can show both dice. Reused for turn
    rolls in a later PR.
* **`DiceRoll`:** immutable result of a roll: `getFirstDie()`, `getSecondDie()`, `getTotal()`. The constructor throws
  `IllegalArgumentException` if a face is outside 1 to 6.

---

### 3.2 Player
Encapsulates one color's state: placed structural pieces, victory points, and in-hand cards. One `Player` is created
for each color in play during setup (Story 1); in Story 2, picking a color means taking that color's `Player`.
`PlayerInventory` was merged into `Player` (team decision 11/04).

* **`Player` Responsibilities:**
  * Identified by its assigned piece color (no separate id or display name).
  * Maintain counts of placed pieces (max 5 settlements, max 4 cities, max 15 roads). Starts with the 2 beginner
    settlements and 2 beginner roads already placed, or zero placed pieces through `forManualSetup(color)`.
  * Maintain counts from other sources of victory points (longest road length, army size, number of victory point dev cards).
  * Hold resource and development card counts. The card maps are never returned directly; other classes use the
    methods below or get a read-only copy.
* **`Player` Key Fields:**
  * `private final PlayerColor color`
  * `private int settlementsPlaced` (init: 2 in beginner mode, 0 in manual mode)
  * `private int citiesPlaced` (init: 0)
  * `private int roadsPlaced` (init: 2 in beginner mode, 0 in manual mode)
  * `private int longestRoadLength`
  * `private int knightsPlayed`
  * `private boolean hasLongestRoad`
  * `private boolean hasLargestArmy`
  * `private final Map<ResourceCardType, Integer> resources`
  * `private final Map<DevCardType, Integer> playableDevCards`
  * `private final Map<DevCardType, Integer> newDevCards` (bought this turn)
  * `private boolean playedDevCardThisTurn`
* **`Player` Key Methods:**
  * `public Player(PlayerColor color)`: Throws `IllegalArgumentException` if `color` is `null`.
  * `public static Player forManualSetup(PlayerColor color)`: full 5/4/15 piece supplies, zero points, and no
    resources/development cards. Uses the same color validation and piece-placement rules as beginner players.
  * `public void placeSettlementPiece()`: Increments `settlementsPlaced`; throws `IllegalStateException` if already 5.
  * `public void placeCityPiece()`: Increments `citiesPlaced` and decrements `settlementsPlaced` (the settlement piece
    returns to the supply); throws `IllegalStateException` if already 4 cities or if there is no settlement to upgrade.
  * `public void placeRoadPiece()`: Increments `roadsPlaced`; throws `IllegalStateException` if already 15.
  * `public int getVictoryPointCount()`: Totals up victory points for win condition check (settlements 1, cities 2).
  * `public int getSettlementsRemaining()`, `getCitiesRemaining()`, `getRoadsRemaining()`: Pieces left in the
    supply (max − placed), for the UI. The placed counts themselves are not exposed.
  * `public void collectResource(ResourceCardType type, int amount)`: Adds to the count for `type`.
  * `public void useResource(ResourceCardType type, int amount)`: Throws `IllegalStateException` if the player does
    not have enough.
  * `public int getResourceCount(ResourceCardType type)`: 0 if the player has none of that type.
  * The resource methods throw `IllegalArgumentException` for a `null` type or an `amount` below 1.
  * `public int getTotalResourceCount()`: When robber is rolled, check if >7
  * `public void collectDevCard(DevCardType type)`: Adds one card. It cannot be played until the next turn.
  * `public void useDevCard(DevCardType type)`: Removes one playable card; a Knight adds 1 to the army. Throws
    `IllegalStateException` if the player has no playable copy (none, or only one bought this turn) or has already
    played a card this turn, and `IllegalArgumentException` for `VICTORY_POINT` (never played).
  * `public int getDevCardCount(DevCardType type)`: Every copy held, including ones bought this turn.
  * `public int getPlayableDevCardCount(DevCardType type)`: Old copies available this turn; zero for Victory Points
    or once a card has been played. Kept separate from the total so a newly bought copy cannot hide an old copy.
  * `public int getKnightsPlayed()`: For Largest Army.
  * `public void endTurn()`: Makes cards bought this turn playable and resets the one-card-per-turn limit.
  * `getVictoryPointCount()` also adds 1 for each Victory Point card held.
  * `getPublicVictoryPointCount()` counts buildings alone, preserving hidden development points in the UI.
  * The development card methods throw `IllegalArgumentException` for a `null` type.

---

### 3.3 GameBoard, Tile, Node, Edge (Topological Model)
Encapsulates Catan's hexagonal board topology using an intersection/edge graph representation to enforce structural placement rules.

* **`GameBoard` Responsibilities:**
  * Construct standard board tiles (4 Forests, 4 Pastures, 4 Fields, 3 Hills, 3 Mountains, 1 Desert).
  * Assign dice roll tokens (2 through 12, excluding 7) adhering to standard layout.
  * Enforce the **Distance Rule**: a settlement cannot be placed on a node adjacent to an already occupied node.
  * Normal roads connect to the player's network and cannot pass through an opponent's building. Setup roads
    must touch the settlement supplied by `GameSession`, which remembers the most recently placed settlement.
  * Keeps track of robber location with `robberTileId` field. 
  * Maintains dictionaries for tiles, nodes, and edges keyed by their ids.
  * Keeps dictionary that maps `playerColor` to `int` node id of starred settlements (indicating the second settlement in the beginner set-up)
* **`GameBoard` Key Methods:**
  * `public GameBoard(TileLayout layout)`: builds empty nodes/edges with the fixed tiles, harbors and robber.
    The `(layout, placements)` constructor additionally applies beginner pieces and resource markers.
  * `getSetupSettlementSpots()`: unoccupied intersections obeying distance, without a road requirement.
  * `placeSetupSettlement(int nodeId, PlayerColor color)`: validates distance, places the building, and records
    that color's second settlement as its resource marker. Further setup settlements for that color are rejected.
  * `getSetupRoadSpots(int nodeId)`: unoccupied edges incident to a valid node.
  * `placeSetupRoad(int edgeId, int settlementId, PlayerColor color)`: requires an unoccupied edge touching
    the specified own settlement. `GameSession` supplies the pending settlement and enforces setup timing.
  * `getSettlementSpots(color)`, `getRoadSpots(color)`, `getCitySpots(color)`: normal building rules.
  * `buildSettlement(int nodeId, PlayerColor color)`, `buildRoad(int edgeId, PlayerColor color)`,
    `buildCity(int nodeId, PlayerColor color)`: validate normal locations and update occupancy.
  * `public List<ResourceCardType> getAdjacentResources(int nodeId)`: Returns resources of the bordering tiles at an intersection for resource distribution.
  * `public List<ResourceCardType> getStartingResources(PlayerColor color)`: Returns resources of the bordering tiles of the second placed settlement in the beginner set-up.
  * `public void moveRobber(int tileId)`: Moves robber to different tile.

* **`Tile` Subcomponent (Terrain Hexes):**
  * State: Holds `int id`, `ResourceCardType resourceProduced` (null for desert tile), `int diceNumber`, and a collection of `Node` references for its corners.
  * Encapsulation Strategy: All the attributes (`id`, `resourceProduced`, `diceNumber`, and `cornerNodes`) are permanent upon initialization (assumes that `GameBoard` creates Nodes before creating Tiles).
  * Accessors: Exposes public getters for its fields, utilizing `List.copyOf()` for its corner node collection to prevent external modification, and `Optional<ResourceCardType>` to prevent returning `null` when calling `getResourceProduced` on the desert tile.

* **`Node` Subcomponent (Intersection):**
  * State: Holds `int id`, a collection of incident `Edge` references, `BuildingType buildingType` (default `NONE`), `PlayerColor buildingColor` (`null` when vacant), and `HarborType harborType` (default `NONE`).
  * Encapsulation Strategy: The `placeBuilding` and `addIncidentEdge` mutators are package-private to restrict setup and placement logic exclusively to `GameBoard`.
  * Accessors: Exposes public getters for its fields (using `List.copyOf()` for the edge collection to prevent external modification) and provides topological helper method `public boolean isOccupied()`.

* **`Edge` Subcomponent (Paths):**
  * State: Holds `int id`, the two fixed endpoint `Node` references (node1, node2), and `PlayerColor roadColor` (`null` when no road is built).   
  * Encapsulation Strategy: The `setRoadColor` mutator is package-private to restrict placement logic exclusively to `GameBoard`.
  * Accessors: Exposes public getters for its fields and provides topological helper method `public boolean isOccupied()`.

* **Board Subcomponent Enums:**
  * **`BuildingType` (Enum)**: `NONE`, `SETTLEMENT`, `CITY`.
  * **`HarborType` (Enum)**: `NONE`, `GENERIC_THREE_FOR_ONE`, `LUMBER_TWO_FOR_ONE`, `WOOL_TWO_FOR_ONE`, `GRAIN_TWO_FOR_ONE`, `BRICK_TWO_FOR_ONE`, `ORE_TWO_FOR_ONE`.

#### Story 1: Game setup UI

`BeginnerLayout` and `BeginnerPlacements` hold the starting setup from [Illustration A](https://cdn.1j1ju.com/medias/7a/18/fd-catan-rulebook.pdf#page=3):
the terrain and dice numbers in tile ID order (robber on tile 9), the starting settlements and roads, and the starred
settlement that decides each color's starting resources (the second settlement in the regular setup).
`BeginnerPlacements.forThreePlayers()` omits red's pieces and star. `GameBoard` is built from both and owns the only
corner, road and harbor numbering (see `docs/design/map_ids_reference.jpg`).

`BoardView` draws the board from `GameBoard` alone: tiles, settlements (nodes), roads (edges), harbors (the two
harbor nodes on one coast edge), starred settlements and the robber. `BoardGeometry` only knows screen positions: the
tile centers row by row and each tile's 6 corners in `Tile.getCornerNodes()` order (clockwise from the upper-left).
A corner's position comes from the tile it belongs to, so the UI and the domain cannot disagree on IDs (issue #25).
The home screen's **New Game** button opens `GameSetupView` in the selected language. Players choose 3 or 4 and a
board setup. **Start Game** becomes available after a count is selected in either mode. `StartingOrderView` shows
every seat's dice and tie rerolls before color selection, in a scrolling panel. Beginner choices show the original
starting-resource hints; manual choices show only colors because the locations have not been chosen yet.

#### Story 8: Manual starting placement

After colors are chosen, manual games open `SetupPlacementView`. Placement order follows A,B,C,C,B,A or
A,B,C,D,D,C,B,A. A setup turn is a settlement followed by its attached road; the second round begins with the
last player immediately after their first road. Completing the final road opens `BoardView` with A ready to roll.
Beginner games open `BoardView` directly, retaining their existing pieces and payouts.

`SetupPlacementView` shows the active color, round, requested piece, placement order, piece supplies, points,
resources and bank counts. `BoardMap` accepts the session's explicit legal setup spots while continuing to use
the same topology and geometry as normal builds. Rejected clicks show a translated message and restore legal
choices. All text is in the English/Spanish bundles, and the sidebar scrolls on short windows. Closing the window
uses the existing quit confirmation during placement as well as during color selection and normal play.

Setup uses pieces but never spends resources or draws development cards. The first settlement pays nothing;
placing the second immediately pays one card per adjacent producing tile, including duplicate resource types.
Desert tiles pay nothing. `GameBoard` records the second settlement's star for rendering and resource queries.
Every normal turn/build/card/robber action is rejected by `GameSession` until setup completes.

Domain BVA is in `Player.md` TC60–TC63, `GameBoard.md` TC70–TC90, and `GameSession.md` TC133–TC175.
F8 covers complete 3/4-player setup, retries, bank conservation and the first normal paid build. Desktop steps are
in [`docs/testing/manual-placement.md`](../testing/manual-placement.md).

---

### 3.4 Bank, Deck, and Card Model
Handles game card reserves and initial resource payouts. 

* **Cards (Resource and development):**
  * `ResourceCardType` (Enum): (`LUMBER`, `WOOL`, `GRAIN`, `BRICK`, `ORE`).
  * `DevCardType` (Enum): (`KNIGHT`, `VICTORY_POINT`, `ROAD_BUILDING`, `YEAR_OF_PLENTY`, `MONOPOLY`)
* **`DevelopmentDeck`: Stack of `DevCardType` values, shuffled upon initialization:**
  * Contains 14 knights, 5 victory points, 2 road building, 2 year of plenty, and 2 monopoly
  * `public DevelopmentDeck(Random random)`: The `Random` is passed in so tests can control the shuffle.
  * `public DevCardType draw()`: Removes and returns top card; throws exception if depleted.
  * `public int getRemainingCount()`
* **`Bank` Responsibilities:**
  * Maintain resource card supply stacks (19 of each type: Lumber, Wool, Grain, Brick, Ore).
  * Maintain the 25-card development card deck.
  * Execute initial resource payouts based on tiles surrounding a player's second settlement.
* **`Bank` Key Methods:**
  * `public Bank(Random random)`: Builds its own `DevelopmentDeck` with this `Random`, so only the bank can draw from it.
  * `public void withdrawResource(ResourceCardType type, int amount)`: Removes `amount` cards from that pile; throws
    `IllegalStateException` if the bank has fewer than `amount`.
  * `public void depositResource(ResourceCardType type, int amount)`: Returns `amount` cards to that pile (when a
    player builds or trades); throws `IllegalStateException` if the pile would go above 19.
  * `public int getResourceCount(ResourceCardType type)`
  * `public DevCardType withdrawDevelopmentCard()`: Removes and returns one development card from the top of the pile.
  * `public int getDevelopmentCardsRemaining()`
  * Throws `IllegalArgumentException` for a null type or `Random`, or an amount below 1.


---

#### Story 6: Development-card UI

`TurnPanel` offers **Buy development card** after rolling and **View / play development cards** before or after
rolling. `BoardView` handles the actions and highlights legal free roads or robber destinations through `BoardMap`.
Pending effects disable competing actions; resolving a before-roll effect restores Roll rather than allowing an
early end. The turn panel scrolls to keep every control reachable on smaller windows.

`DevelopmentCardsDialog` shows only the current player's private card types, held/playable counts, total points,
army count, and rules. New cards are disabled and Victory Points have no Play button. A purchase opens this hand
without revealing the card type in the shared status message. Public scores exclude hidden development points.

`ResourceSelectionDialog` supports Monopoly and Year of Plenty. The latter shows nonempty bank piles and counts,
and requires two available cards for duplicate choices. Confirm performs the effect; Cancel, Escape, and window
close do not consume a card. All new text comes from the English/Spanish bundles with locale-specific formatting.
Desktop validation steps, including the shared mandatory-discard regression, are in
[`docs/testing/development-cards.md`](../testing/development-cards.md).

#### Story 10: Player-to-player trading

`TurnPanel` has a separate **Trade with player** action through `TurnListener.tradeWithPlayer()` and `BoardView`.
`PlayerTradeDialog` lets the current player choose another participating color and whole-number quantities for
all five resources. Zero-valued controls are omitted from the submitted maps. The preview shows only proposed
cards, and each side must be nonempty with different types on the two sides. Resource stocks never populate or
limit controls in a way that exposes another player's remaining hand.

Submitting replaces the editor with a translated handoff to the selected partner and the exact two-way terms.
Accept transfers the whole exchange once, Decline moves nothing, and Cancel belongs to the offering player.
Escape and window close cancel the pending proposal through the same domain command. Failed acceptance leaves
an error and the response controls available for retry or cancellation. Closing refreshes resource totals and
restores normal turn controls. Multiple trades may occur between builds or purchases on the same turn.

`GameSession.requireNoPendingAction` also blocks commands during a player offer; new harbor/bank trading must use
that shared guard. Player trades use the existing Player collection/use methods directly, without changing the
bank, development deck, other players, pieces, points or current turn. Story 9 keeps its own bank/harbor dialog;
shared turn controls and translation additions need to be retained when merging both features.

BVA is in `TradeOffer.md` TC1–TC20 and `GameSession.md` TC300–TC352. Each case has an individual test commit.
F10 exercises complete exchanges and offer closing through real collaborators. Desktop checks are documented in
[`docs/testing/player-trading.md`](../testing/player-trading.md).

### 3.5 Language support (i18n)
The player picks a language on the home screen. Adding a language needs no Java changes (issue #15).

* **`src/main/resources/languages.properties`**: `languages=en,es`, in menu order. The first language is selected at startup.
* **`messages_<code>.properties`**: one file per language with every piece of user-visible text (`home.newGameButton=New Game`).
  `MessageBundlesTest` fails the build if a listed language is missing its file or any key that English has.
* **`LanguageOptions`** (package `language`): reads the language list and returns it as a read-only `List<Locale>`.
  Throws `IllegalArgumentException` if the file is `null`, has no `languages` entry, or lists no languages.
* **UI**: every screen gets its text from the `ResourceBundle` for the chosen `Locale`, never from hardcoded strings.
  The language menu shows each language in its own language ("English", "Español").
* **To add a language**: add its code to `languages.properties` and add `messages_<code>.properties` with every key.
