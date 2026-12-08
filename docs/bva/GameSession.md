# BVA: `GameSession`

This PR covers the end of Story 1 (a game starts with 3 or 4 players, a full bank, and the beginner board) and Story 2
(roll for starting order, pick colors, receive starting resources, turn order). Turn play comes in a later PR.

The game moves through three phases: **rolling** (nobody has rolled yet), **picking** (seats pick colors in roll
order), and **playing** (everyone has picked; the pick order is the turn order).

The roll itself is tested in `StartingRollOff.md` with a stubbed `Random`. These tests use a real `Random` and read the
order that `rollForStartingOrder()` returns, so they check that `GameSession` follows that order whatever the dice say.

Starting resources come from `GameBoard.getStartingResources(color)`. Blue's are lumber, ore, and brick (the Story 2
example); red's are grain and 2 lumber.

## Step 1: Inputs and outputs

| | |
|---|---|
| **Inputs** | `playerCount` and `random` (constructor), `color`, `type` |
| **State** | the phase, the pick order, which colors are taken, each player's cards and points, the bank's cards |
| **Outputs** | the pick order, the seat to pick, available colors, turn order, current color, card and point counts, or an exception |

## Steps 2–3: Catalog types and boundary values

For whole numbers, the catalog's "LOW − ε" and "HIGH + ε" are LOW − 1 and HIGH + 1.

### Intervals

| Input / state | Interval | LOW − 1 | LOW | HIGH | HIGH + 1 |
|---|---|---|---|---|---|
| `playerCount` | [3, 4] | 2 → TC2 (throws) | 3 → TC3 | 4 → TC1 | 5 → TC4 (throws) |
| colors picked so far | [0, playerCount] | can't set | 0 → TC8 (first seat picks) | playerCount → TC16 (last pick ends picking) | playerCount + 1 → TC17 (throws) |

### Collections

| State | Empty | One | Many | Full |
|---|---|---|---|---|
| available colors | TC16 (everyone picked) | — | TC11 (one taken) | TC1 (4 players), TC3 (3 players, no red) |
| turn order | TC10 (before anyone picks) | — | — | TC16 (all picked, in pick order) |

### Pointers

| Input | Valid value | `null` |
|---|---|---|
| `random` | a `Random` → TC1 | TC5 (throws) |
| `color` in `pickColor` | a color → TC12 | TC15 (throws) |
| `color` in the count getters | a picked color → TC12 | TC21 (throws) |
| `type` in the count getters | a resource type → TC12 | TC22 (throws) |

### Cases

| Input / state | Values tested | Why |
|---|---|---|
| phase when rolling | rolling → TC6; picking → TC7 (throws) | the roll happens once |
| phase when picking | rolling → TC23 (throws); picking → TC12; playing → TC17 (throws) | colors are picked only after the roll and only once per seat |
| color picked | free → TC12; taken → TC13 (throws); red with 3 players → TC14 (throws) | each color once, only colors in play |
| starting resources | 3 different types (blue) → TC12; 2 of one type (red) → TC18 | one card per hex, so a type can come twice |
| phase when asking for the current color | picking → TC19 (throws); playing → TC16 | there is no turn until everyone has picked |
| color in the count getters | picked → TC12; not picked → TC20 (throws) | only players in the game have cards |

## Step 4: Test cases

### Method under test: `GameSession(int playerCount, Random random)`

|     | State of the System | Expected output | Implemented? |
|-----|---------------------|-----------------|--------------|
| TC1 | `playerCount` = 4 | available colors: `BLUE, ORANGE, WHITE, RED`; bank has 19 of every resource | :white_check_mark: |
| TC2 | `playerCount` = 2 | `IllegalArgumentException` with a message saying a game needs 3 or 4 players (was 2) | :white_check_mark: |
| TC3 | `playerCount` = 3 | available colors: `BLUE, ORANGE, WHITE` (no red) | :white_check_mark: |
| TC4 | `playerCount` = 5 | `IllegalArgumentException` with a message saying a game needs 3 or 4 players (was 5) | :white_check_mark: |
| TC5 | `random` = `null` | `IllegalArgumentException` with a message saying a `Random` is required | :white_check_mark: |

### Method under test: `rollForStartingOrder()`

|     | State of the System | Expected output | Implemented? |
|-----|---------------------|-----------------|--------------|
| TC6 | new 4-player game | a list of seats 1–4, each once | :white_check_mark: |
| TC7 | already rolled | `IllegalStateException` with a message saying the starting order was already rolled | :white_check_mark: |

### Method under test: `getSeatToPick()`

|     | State of the System | Expected output | Implemented? |
|-----|---------------------|-----------------|--------------|
| TC8 | rolled, nobody has picked | the first seat in the rolled order | :white_check_mark: |
| TC9 | not rolled yet | `IllegalStateException` with a message saying players are not picking colors | :white_check_mark: |

### Method under test: `getTurnOrder()`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC10 | rolled, nobody has picked | empty list | :white_check_mark: |

### Method under test: `getAvailableColors()`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC11 | 4 players, first seat picked `BLUE` | `ORANGE, WHITE, RED` | :white_check_mark: |

### Method under test: `pickColor(PlayerColor color)`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC12 | 4 players, rolled, first seat picks `BLUE` | blue has 1 lumber, 1 ore, 1 brick, 0 grain, 0 wool, and 2 victory points; the bank has 18 lumber, 18 ore, 18 brick, 19 grain, 19 wool; the second seat in the rolled order picks next | :white_check_mark: |
| TC13 | first seat picked `BLUE`, second seat picks `BLUE` | `IllegalStateException` with a message saying blue is already taken; still the second seat to pick | :white_check_mark: |
| TC14 | 3 players, first seat picks `RED` | `IllegalStateException` with a message saying red is not in play; still the first seat to pick | :white_check_mark: |
| TC15 | `color` = `null` | `IllegalArgumentException` with a message saying a color is required | :white_check_mark: |
| TC16 | 3 players, seats pick `WHITE`, `BLUE`, `ORANGE` in rolled order | turn order `WHITE, BLUE, ORANGE`; current color `WHITE`; no colors available | :white_check_mark: |
| TC17 | 3 players, all 3 have picked, `pickColor(RED)` | `IllegalStateException` with a message saying players are not picking colors | :white_check_mark: |
| TC18 | 4 players, first seat picks `RED` | red has 1 grain and 2 lumber; the bank has 18 grain and 17 lumber | :white_check_mark: |
| TC23 | not rolled yet, `pickColor(BLUE)` | `IllegalStateException` with a message saying players are not picking colors; blue is still available | :white_check_mark: |

### Method under test: `getCurrentColor()`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC19 | rolled, still picking | `IllegalStateException` with a message saying players are still picking colors | :white_check_mark: |

### Methods under test: `getResourceCount(PlayerColor, ResourceCardType)`, `getVictoryPointCount(PlayerColor)`, `getBankResourceCount(ResourceCardType)`

Checked in TC1, TC12, TC16 and TC18. Only the error cases need their own tests.

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC20 | nobody picked `ORANGE`, ask for orange's lumber | `IllegalArgumentException` with a message saying no player has picked orange | :white_check_mark: |
| TC21 | `color` = `null` in `getVictoryPointCount` | `IllegalArgumentException` with a message saying a color is required | :white_check_mark: |
| TC22 | `type` = `null` in `getBankResourceCount` | `IllegalArgumentException` with a message saying the resource type is required | :white_check_mark: |

## Story 3: Turn loop (#31)

This part adds rolling the dice, paying out resources, and ending the turn. It covers Story 3 criteria 1–8. Who is
owed what comes from `GameBoard.getProduction` (`GameBoard.md`), and the shortage rule is in `Bank.payProduction`
(`Bank.md`), so the tests here only check that a roll hands out those cards, and that a 7 hands out nothing. Skipping
the robber's hex (part of criterion 4) comes with Story 4. Making bought development cards playable at the end of a turn (criterion 9) comes with
Story 6, since nothing in `GameSession` gives out development cards yet.

New state: the index of the current player in the turn order, and whether that player has rolled this turn.

The dice themselves are tested in `Dice.md` and `DiceRoll.md` with a stubbed `Random`. Tests that need a known roll pass
`new Dice(stub)` to the constructor `GameSession(playerCount, random, dice)`; the rest use a real `Random`.

Tests set up a 3-player game where the seats pick `WHITE`, `BLUE`, `ORANGE`, so the turn order is
`WHITE, BLUE, ORANGE`.

### Steps 2–3: Catalog types and boundary values (turn loop)

#### Intervals

| State | Interval | LOW − 1 | LOW | HIGH | HIGH + 1 |
|---|---|---|---|---|---|
| current player's place in the turn order | [0, playerCount − 1] | -1: can't set (starts at 0, only goes up) | 0 → TC29 (first player ends turn) | playerCount − 1 → TC30 (last player ends turn) | playerCount: can't set (wraps back to 0, TC30) |
| rolls this turn | [0, 1] | -1: can't set | 0 → TC25, TC28 | 1 → TC26, TC29 | 2: can't set (second roll throws, TC26) |

#### Cases

| State | Values tested | Why |
|---|---|---|
| `dice` (constructor) | `null` → TC32 (throws) | same as `random` (TC5) |
| roll total | 7 → TC25 (nobody collects); 8 → TC33 (two players collect) | a 7 pays nothing (criterion 6) |
| phase when rolling | picking → TC24 (throws); playing → TC25 | turns start only after everyone has picked |
| phase when ending the turn | picking → TC31 (throws); playing → TC29 | same |
| rolled this turn when ending | no → TC28 (throws); yes → TC29 | the player must roll before ending the turn |
| a new turn | next player rolls after the turn passes → TC27 | the "already rolled" flag resets for the next player |

### Method under test: `rollDice()`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC24 | rolled for order, still picking | `IllegalStateException` with a message saying players are still picking colors | :white_check_mark: |
| TC25 | `WHITE`'s turn, dice stubbed to roll 3 and 4 | a `DiceRoll` of 3 and 4 (total 7); nobody's resources and the bank change | :white_check_mark: |
| TC26 | `WHITE` already rolled this turn | `IllegalStateException` with a message saying white already rolled this turn | :white_check_mark: |
| TC27 | `WHITE` rolled and ended the turn; `BLUE` rolls | returns a `DiceRoll` (the flag reset for the new turn) | :white_check_mark: |
| TC33 | `WHITE`'s turn, dice stubbed to roll 2 and 6 (total 8) | white gets 1 ore (hex 11) and blue 1 lumber (hex 12); bank has 16 ore and 16 lumber | :white_check_mark: |

### Method under test: `endTurn()`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC28 | `WHITE`'s turn, not rolled yet | `IllegalStateException` with a message saying white must roll before ending the turn; still `WHITE`'s turn | :white_check_mark: |
| TC29 | `WHITE` rolled | current color is `BLUE` | :white_check_mark: |
| TC30 | `WHITE`, `BLUE`, `ORANGE` each rolled and ended their turn | current color is `WHITE` again (wraps after the last player) | :white_check_mark: |
| TC31 | rolled for order, still picking | `IllegalStateException` with a message saying players are still picking colors | :white_check_mark: |

### Method under test: `GameSession(int playerCount, Random random, Dice dice)`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC32 | `dice` = `null` | `IllegalArgumentException` with a message saying dice are required | :white_check_mark: |

### Method under test: `getBoard()`

Gives `BoardView` the board this game is played on, so the UI draws the same nodes and edges that `GameSession` pays
out from.

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC34 | new 3-player game | the board's starred settlements are orange's, blue's and white's (no red), so it is the 3-player board | :white_check_mark: |

### Method under test: `getStartingRolls()`

Passes on `StartingRollOff.getRounds()` (tested in `StartingRollOff.md`) so the UI can show each seat's dice.

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC35 | 4 players, rolled for starting order | the first round has a roll for each of seats 1–4 | :white_check_mark: |

## Story 5: Building (#33)

`buildRoad(edgeId)`, `buildSettlement(nodeId)` and `buildCity(nodeId)` build for the current player (Story 5 criteria
1–3 and 6–9). The checks run in this order, and nothing changes unless all of them pass:

1. the player has rolled this turn and finished with the robber (Story 4, TC77);
2. the spot is legal (`GameBoard.getRoadSpots` and the others, tested in `GameBoard.md`);
3. the player has every card the piece costs (road: brick, lumber; settlement: brick, lumber, wool, grain;
   city: 3 ore, 2 grain);
4. the player has a piece left (`Player.placeRoadPiece` and the others throw without changing anything, tested in
   `Player.md`).

Then the cards go from the player to the bank, the piece goes on the board, and the player's piece count and points
change (`Player` counts 1 point per settlement and 2 per city).

All three builds share these steps, so the cost check and the piece check are tested once (on a road). Running out of
pieces needs 13 more roads and is already tested in `Player.md`, so it has no test here.

Tests use the 3-player game with turn order `WHITE, BLUE, ORANGE` and stubbed dice. White starts with 1 grain, 1 brick,
1 lumber, settlements on 19 and 35, and roads on edges 25 (18–19) and 37 (24–35).

### Steps 2–3: Catalog types and boundary values

| Input / state | Catalog type | Values tested |
|---|---|---|
| phase | Cases | picking → TC44 (throws); playing → TC37 |
| rolled this turn | Cases | no → TC36 (throws); yes → TC37 |
| spot | Cases | legal → TC37, TC40, TC42; illegal → TC38, TC41, TC43 (throw, nothing changes) |
| cards vs. cost | Interval [cost, …] | exactly the cost → TC37, TC40, TC42 (left with 0); one short → TC39 (throws) |
| piece built | Cases | road → TC37; settlement → TC40; city → TC42 (settlement goes back to the supply) |

### Methods under test: `buildRoad`, `buildSettlement`, `buildCity`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC36 | white's turn, not rolled, `buildRoad(24)` | `IllegalStateException` with a message saying white must roll before building; edge 24 still empty | :white_check_mark: |
| TC37 | white rolls 2, `buildRoad(24)` (17–18) | edge 24 has a white road; white has 0 brick and 0 lumber; the bank has 18 brick and 18 lumber; white has 12 roads left | :white_check_mark: |
| TC38 | white rolls 2, `buildRoad(0)` | `IllegalStateException` with a message saying edge 0 is not a legal spot for a white road; white still has 1 brick and 1 lumber | :white_check_mark: |
| TC39 | white rolls 2, builds a road on 24, then `buildRoad(23)` | `IllegalStateException` with a message saying white cannot afford a road; edge 23 still empty; white still has 12 roads left | :white_check_mark: |
| TC40 | white rolls 5 (+1 wool) and builds a road on 24; blue rolls 6 (white +1 brick); orange rolls 11 (white +1 lumber); white rolls 2, `buildSettlement(17)` | corner 17 has a white settlement; white has 0 brick, lumber, wool and grain; white has 3 points and 2 settlements left | :white_check_mark: |
| TC41 | white rolls 2, `buildSettlement(0)` | `IllegalStateException` with a message saying node 0 is not a legal spot for a white settlement | :white_check_mark: |
| TC42 | white, blue and orange each roll 8 (white +1 ore each time); white rolls 12 (+1 grain), `buildCity(19)` | corner 19 has a white city; white has 0 ore and 0 grain; white has 3 points (city 2 + settlement 1), 3 cities and 4 settlements left; the bank has 17 ore and 17 grain | :white_check_mark: |
| TC43 | white rolls 2, `buildCity(13)` (orange's settlement) | `IllegalStateException` with a message saying node 13 is not a legal spot for a white city | :white_check_mark: |
| TC44 | still picking colors, `buildRoad(24)` | `IllegalStateException` with a message saying players are still picking colors | :white_check_mark: |

`getRoadsRemaining`, `getSettlementsRemaining` and `getCitiesRemaining` pass the counts on from `Player` (tested in
`Player.md`); they are checked in TC37, TC40 and TC42.

## Story 4: Rolling a 7 (#32)

After a 7 nobody collects (Story 3), and the turn goes through the robber steps before the roller can build or end the
turn (Story 4 criteria 2–8). `getRobberStep()` returns where the turn is:

1. **DISCARD**: every player (the roller too) with more than 7 cards owes half, rounded down (`getDiscardsOwed()`).
   Each one calls `discard(color, cards)` with exactly that many cards they hold; the cards go back to the bank.
2. **MOVE**: the roller calls `moveRobber(tileId)` (`GameBoard.moveRobber`, tested in `GameBoard.md`).
3. **STEAL**: if any opponent next to the new hex has a card, the roller calls `steal(color)` with one of
   `getStealTargets()`. One random card moves from that player to the roller, without going through the bank
   (`Player.loseRandomResource`, tested with a stubbed `Random` in `Player.md`). With no targets this step is skipped.
4. **NONE**: back to a normal turn. This is also the step on any turn without a 7.

When only one opponent can be robbed, the UI steals from them without asking (use case 6b); the domain still takes the
`steal` call. Building and `endTurn()` throw until the step is NONE (Story 4 criterion 8, Story 5 criterion 1).

Tests use the 3-player game (turn order `WHITE, BLUE, ORANGE`, 3 cards each) with stubbed dice. Each 6 pays white 1
brick (hex 4, corner 19) and orange 1 grain (hex 17, corner 42), and nobody else, so a run of 6s builds up white's and
orange's hands. A 2 pays nobody (only red touches hex 1, and red is not in a 3-player game).

The steal takes a random card, so where the victim holds more than one type the tests check that the roller gained
exactly the card the victim lost (1 more card in total, and the same type).

**Change to Story 3 tests:** the turn-loop tests that rolled real dice and then ended the turn (TC27, TC29, TC30) now roll stubbed 2s, since a random 7 would block ending the turn. The F3 "ending the turn" scenario rolls 1 and 1 for the same reason.

**Change to Story 5 tests:** TC37–TC44 rolled a 7 to get a turn where nobody collects. A 7 now starts the robber, so
they roll a 2 instead.

### Steps 2–3: Catalog types and boundary values

#### Intervals

| Input / state | Interval | LOW − 1 | LOW | HIGH | HIGH + 1 |
|---|---|---|---|---|---|
| cards held when a 7 is rolled (no discard) | [0, 7] | — | 3 → TC45 | 7 → TC46 | 8 → TC47 (owes 4) |
| cards held (discard half, rounded down) | [8, …] | 7 → TC46 (owes nothing) | 8 → TC47 (owes 4) | — | 9 → TC48 (owes 4, rounded down) |
| cards in a discard | [owed, owed] | 3 → TC52 (throws) | 4 → TC50 | 4 → TC50 | 5 → TC53 (throws) |
| amount of one type in a discard | [1, …] | 0 → TC55 (throws) | 1 → TC60 | — | — |

#### Collections

| State | Empty | One | Many |
|---|---|---|---|
| players owing a discard | TC45, TC46 | TC50 (after white discards) | TC47, TC48 |
| types in a discard | — | TC50 | TC60 |
| steal targets | own hex only → TC63; victim has 0 cards → TC67 | TC65 | TC64 |

#### Cases

| Case | Values tested |
|---|---|
| roll | 7 → TC45; not 7 → TC49 |
| roller owes a discard | yes → TC48; no → TC47 |
| who discards | owes → TC50; owes nothing → TC56; already discarded → TC57 |
| cards in a discard | held → TC50; not held → TC54 (throws, nothing changes) |
| `moveRobber` during | DISCARD → TC61 (throws); MOVE → TC63; NONE → TC62 (throws) |
| target hex | the robber's hex → TC66 (throws) |
| `steal` during | STEAL → TC68; MOVE → TC71 (throws) |
| who is robbed | a target → TC68, TC69; not a target → TC70 (throws) |
| `endTurn` during | DISCARD → TC73; MOVE → TC74; STEAL → TC75 (all throw); NONE after a steal → TC76 |
| building during the robber | MOVE → TC77 (throws) |
| robbed hex's number rolled later | TC78 (pays nothing) |

#### Pointers

| Input | `null` |
|---|---|
| `cards` (`discard`) | TC58 (throws) |
| `color` (`discard`) | TC59 (throws) |
| `color` (`steal`) | TC72 (throws) |

### Methods under test: `rollDice()` (a 7), `getRobberStep()`, `getDiscardsOwed()`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC45 | white rolls 7 (everyone has 3 cards) | step MOVE; `getDiscardsOwed()` is empty | :white_check_mark: |
| TC46 | four 6s (white and orange have 7 cards), blue rolls 7 | step MOVE; `getDiscardsOwed()` is empty | :white_check_mark: |
| TC47 | five 6s (white and orange have 8 cards), orange rolls 7 | step DISCARD; `getDiscardsOwed()` is `{WHITE=4, ORANGE=4}` | :white_check_mark: |
| TC48 | six 6s (white and orange have 9 cards), white rolls 7 | step DISCARD; `getDiscardsOwed()` is `{WHITE=4, ORANGE=4}` | :white_check_mark: |
| TC49 | white's turn before rolling, then white rolls 6 | step NONE both times; `getDiscardsOwed()` is empty | :white_check_mark: |

### Method under test: `discard(PlayerColor color, Map<ResourceCardType, Integer> cards)`

All of these start from TC47 (white: 1 grain, 6 brick, 1 lumber; orange: 1 ore, 7 grain; the bank has 12 brick).

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC50 | `discard(WHITE, {BRICK=4})` | white has 2 brick; the bank has 16 brick; `getDiscardsOwed()` is `{ORANGE=4}`; step DISCARD | :white_check_mark: |
| TC51 | white discards 4 brick, then `discard(ORANGE, {GRAIN=4})` | orange has 3 grain; `getDiscardsOwed()` is empty; step MOVE | :white_check_mark: |
| TC52 | `discard(WHITE, {BRICK=3})` | `IllegalStateException` with a message saying white must discard 4 cards (was 3); white still has 6 brick | :white_check_mark: |
| TC53 | `discard(WHITE, {BRICK=5})` | `IllegalStateException` with a message saying white must discard 4 cards (was 5); white still has 6 brick | :white_check_mark: |
| TC54 | `discard(WHITE, {ORE=4})` | `IllegalStateException` with a message saying white has 0 ore but tried to discard 4; nothing changes | :white_check_mark: |
| TC55 | `discard(WHITE, {BRICK=4, ORE=0})` | `IllegalArgumentException` with a message saying discard amounts must be at least 1 (was 0 ore); nothing changes | :white_check_mark: |
| TC56 | `discard(BLUE, {LUMBER=1})` | `IllegalStateException` with a message saying blue does not need to discard | :white_check_mark: |
| TC57 | white discards 4 brick, then `discard(WHITE, {BRICK=1})` | `IllegalStateException` with a message saying white does not need to discard; white still has 2 brick | :white_check_mark: |
| TC58 | `discard(WHITE, null)` | `IllegalArgumentException` with a message saying the cards to discard are required | :white_check_mark: |
| TC59 | `discard(null, {BRICK=4})` | `IllegalArgumentException` with a message saying a color is required | :white_check_mark: |
| TC60 | `discard(WHITE, {GRAIN=1, BRICK=2, LUMBER=1})` | white has 0 grain, 4 brick, 0 lumber; the bank gets back 1 grain, 2 brick, 1 lumber | :white_check_mark: |

### Methods under test: `moveRobber(int tileId)`, `getStealTargets()`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC61 | TC47 (nobody has discarded), `moveRobber(4)` | `IllegalStateException` with a message saying players must discard before the robber moves; robber still on 9 | :white_check_mark: |
| TC62 | white rolls 6, `moveRobber(4)` | `IllegalStateException` with a message saying there is no robber to move; robber still on 9 | :white_check_mark: |
| TC63 | white rolls 7, `moveRobber(4)` (only white's own 19 is there) | robber on 4; `getStealTargets()` is empty; step NONE | :white_check_mark: |
| TC64 | white rolls 7, `moveRobber(13)` (blue's 40, orange's 42) | robber on 13; `getStealTargets()` is `{BLUE, ORANGE}`; step STEAL | :white_check_mark: |
| TC65 | white rolls 7, `moveRobber(2)` (orange's 13) | robber on 2; `getStealTargets()` is `{ORANGE}`; step STEAL | :white_check_mark: |
| TC66 | white rolls 7, `moveRobber(9)` | `IllegalStateException` with a message saying the robber is already on tile 9; step still MOVE | :white_check_mark: |
| TC67 | white and blue roll 2s and blue builds a road (blue keeps 1 ore); orange rolls 7, moves the robber to 16 (blue's 40) and steals blue's ore; then white rolls 7 and calls `moveRobber(12)` (blue's 40, blue has 0 cards) | `getStealTargets()` is empty; step NONE | :white_check_mark: |

### Method under test: `steal(PlayerColor color)`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC68 | TC65, `steal(ORANGE)` (orange: 1 ore, 2 grain) | white has 4 cards and orange 2; the type white gained is the type orange lost; the bank is unchanged; step NONE | :white_check_mark: |
| TC69 | TC64, `steal(BLUE)` (blue: 1 lumber, 1 ore, 1 brick) | white has 4 cards and blue 2; the type white gained is the type blue lost; step NONE | :white_check_mark: |
| TC70 | TC65, `steal(BLUE)` | `IllegalStateException` with a message saying blue cannot be robbed; nothing changes; step still STEAL | :white_check_mark: |
| TC71 | white rolls 7 (step MOVE), `steal(ORANGE)` | `IllegalStateException` with a message saying there is nobody to steal from | :white_check_mark: |
| TC72 | TC65, `steal(null)` | `IllegalArgumentException` with a message saying a color is required | :white_check_mark: |

### Methods under test: `endTurn()`, `buildRoad(int)`, `rollDice()` after the robber moves

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC73 | TC47 (step DISCARD), orange calls `endTurn()` | `IllegalStateException` with a message saying orange must finish with the robber before ending the turn; still orange's turn | :white_check_mark: |
| TC74 | white rolls 7 (step MOVE), `endTurn()` | `IllegalStateException` with a message saying white must finish with the robber before ending the turn | :white_check_mark: |
| TC75 | TC65 (step STEAL), `endTurn()` | `IllegalStateException` with a message saying white must finish with the robber before ending the turn | :white_check_mark: |
| TC76 | TC68 (step NONE), `endTurn()` | blue's turn; step NONE | :white_check_mark: |
| TC77 | white rolls 7 (step MOVE), `buildRoad(24)` | `IllegalStateException` with a message saying white must finish with the robber before building; edge 24 still empty | :white_check_mark: |
| TC78 | TC63 (robber on brick hex 4), white ends the turn, blue rolls 6 | white still has 1 brick; orange has 3 grain (hex 17 still pays) | :white_check_mark: |

## Story 6: development cards

The session delegates card age and the one-card limit to `Player`. Buying removes and returns the top card.
Costs return to the bank; an unsuccessful purchase never draws a card or pays a partial cost.
Tests use real board production to fund purchases, with injected deterministic dice and a seeded deck.

### Catalog types and boundaries

| Input / state | Catalog type | Values tested |
|---|---|---|
| Purchase resources | Counts | Vary ore, wool, and grain independently over 0, 1, 2 while the other two stay at 1: TC79, TC81, TC111–TC115; failures preserve the entire hand, bank, held development cards, deck, and turn state |
| Deck size | Counts | 25 → 24; all cards through 1 → 0; affordable attempt at 0 |
| Card age | Ordered states | Just bought; next turn; old and new copies together |
| Plays per turn | Counts | 0 → 1; rejected second play; reset next turn |
| Action timing | Ordered states | Before roll; after roll; pending robber/free-road effect; after resolution |
| Free roads / pieces | Counts | 2, 1, 0; occupied spot; enclosed network with 1 or 0 legal edges |
| Bank supply for Plenty | Counts | 0, 1, exactly 2, more than 2; same and different types |
| Monopoly opponents' supply | Counts | 0, 1, multiple; all resource types; own hand/bank unchanged |
| Query arguments | Pointer / enumeration | Valid type and color; null; unpicked color |
| Victory Points / Knights | Counts | Public vs private score; army 0 → 1 → 2; played card removed permanently |

### Methods: `buyDevelopmentCard()`, `getDevelopmentCardsRemaining()`, `getDevCardCount(color, type)`,
`getPlayableDevCardCount(type)`, `hasRolledThisTurn()`, `endTurn()`

| ID | State | Expected output | Implemented? |
|---|---|---|---|
| TC79 | Rolled, exactly 1 ore, 1 wool, 1 grain; top card Knight | All three cost resources become 0; bank gains 1 of each; gains top card; deck 25 → 24; playable count 0 | :white_check_mark: |
| TC80 | Before rolling | Rolled flag false; purchase throws, deck stays 25 | :white_check_mark: |
| TC81 | Rolled, 0 ore, 1 wool, 1 grain | Throws; entire hand, bank, held development cards, deck, and turn state unchanged | :white_check_mark: |
| TC111 | Rolled, 1 ore, 0 wool, 1 grain | Throws; entire hand, bank, held development cards, deck, and turn state unchanged | :white_check_mark: |
| TC112 | After an earlier purchase, rolled with 1 ore, 1 wool, 0 grain | Throws; entire hand, bank, held development cards, deck, and turn state unchanged | :white_check_mark: |
| TC113 | Rolled, 2 ore, 1 wool, 1 grain | Pays exactly the cost; keeps 1 ore; receives top card; other hand/bank piles unchanged | :white_check_mark: |
| TC114 | Rolled, 1 ore, 2 wool, 1 grain | Pays exactly the cost; keeps 1 wool; receives top card; other hand/bank piles unchanged | :white_check_mark: |
| TC115 | Rolled, 1 ore, 1 wool, 2 grain | Pays exactly the cost; keeps 1 grain; receives top card; other hand/bank piles unchanged | :white_check_mark: |
| TC82 | Buy Knight, finish turn, rotate back | Card playable count 1 before rolling next turn | :white_check_mark: |
| TC83 | Buy Victory Point | Score immediately 2 → 3; playable count stays 0 | :white_check_mark: |

### Methods: `playKnight()`, `getKnightsPlayed(color)`, `rollDice()`

| ID | State | Expected output | Implemented? |
|---|---|---|---|
| TC84 | Mature Knight, before or after roll | Consumed permanently; army 0 → 1; MOVE then STEAL; roll flag unchanged | :white_check_mark: |
| TC85 | Mature Knight, over 7 resources | No discards; hand unchanged until stealing | :white_check_mark: |
| TC86 | Knight before roll, movement pending | Rolling throws without setting rolled flag; after movement normal roll and end work | :white_check_mark: |
| TC87 | Knight bought this turn | Play throws; count 1, army 0, robber NONE | :white_check_mark: |
| TC88 | No Knight held | Play throws; robber NONE | :white_check_mark: |
| TC89 | Rolled 7, still resolving robber, mature Knight held | Play and buy throw; Knight count and army unchanged | :white_check_mark: |
| TC90 | Colors not picked | Play throws `IllegalStateException` | :white_check_mark: |

### Method: `playYearOfPlenty(first, second)`

| ID | State | Expected output | Implemented? |
|---|---|---|---|
| TC91 | Mature card, bank has ore/wool; choose different or same type | Exactly 2 cards transfer from bank, card consumed, deck unchanged | :white_check_mark: |
| TC92 | Already played Year of Plenty this turn | Throws; no wool transferred | :white_check_mark: |
| TC93 | Bank has 0 or 1 brick, request 2 brick | Throws atomically; card retained; retry ore/ore succeeds | :white_check_mark: |
| TC94 | Wool available, brick unavailable; choose wool/brick | Throws before any transfer; card retained | :white_check_mark: |
| TC95 | First or second choice null | `IllegalArgumentException`; card retained | :white_check_mark: |

### Method: `playMonopoly(type)`

| ID | State | Expected output | Implemented? |
|---|---|---|---|
| TC96 | Each of the 5 types; opponents hold 0, 1 or multiple cards | All opponents' chosen cards transfer, own cards retained; bank/deck unchanged; card consumed | :white_check_mark: |
| TC97 | Null type | `IllegalArgumentException`; Monopoly retained | :white_check_mark: |

### Methods: `playRoadBuilding()`, `placeFreeRoad(edgeId)`, `getFreeRoadsRemaining()`

| ID | State | Expected output | Implemented? |
|---|---|---|---|
| TC98 | Mature card, before or after rolling, 13 pieces left | Card consumed; 2 → 1 → 0 free placements; legal roads placed, no resources spent, deck unchanged | :white_check_mark: |
| TC99 | Free roads pending, occupied edge 25 | Throws; no reserve or free placement used | :white_check_mark: |
| TC100 | No free roads pending | Placement throws; pending count 0 | :white_check_mark: |
| TC101 | 0 or 1 road pieces left | Consume card; place only remaining pieces; can roll and end afterward | :white_check_mark: |
| TC102 | 2 then 1 free roads pending before roll | Rolling or playing another card throws until both placed | :white_check_mark: |
| TC103 | Free roads pending after roll | End, purchase, and paid building throw; pending count unchanged | :white_check_mark: |

### Method: `getPublicVictoryPointCount(color)`

| ID | State | Expected output | Implemented? |
|---|---|---|---|
| TC104 | White buys Victory Point, buildings unchanged | Public score remains 2; private total is 3 | :white_check_mark: |

### Additional placement and supply boundaries

| ID | Method / state | Expected output | Implemented? |
|---|---|---|---|
| TC105 | `playYearOfPlenty`: bank has exactly 1 brick (mixed request) or 2 brick (same-type request) | Choice succeeds and empties brick pile | :white_check_mark: |
| TC106 | `playRoadBuilding` / `placeFreeRoad`: network enclosed by opponents, 0 or 1 legal edges left | Completes immediately or after last edge; unused placements expire; turn can proceed | :white_check_mark: |

TC106 uses package-private edge placement to arrange the enclosed board boundary without a long preceding game.

| ID | Method / state | Expected output | Implemented? |
|---|---|---|---|
| TC107 | `buyDevelopmentCard`: buy all 25 cards through normal production and payments, then try an affordable purchase | Throws; all resources, held development cards, and bank piles unchanged; deck stays 0 | :white_check_mark: |
| TC108 | `playKnight`: one old and one just-bought Knight | Old copy plays; new copy waits; next turn new copy becomes playable | :white_check_mark: |
| TC109 | `playKnight`: two mature Knights | Only one plays this turn; second retained and playable on next turn | :white_check_mark: |
| TC110 | Development-card queries with null type/color or unpicked RED | `IllegalArgumentException`; no state changes | :white_check_mark: |

## Story 7: Special cards and win condition

`GameSession` tracks `longestRoadHolder` and `largestArmyHolder` (`Optional<PlayerColor>`) so `Player` does not need
to know about them. Victory points combine `Player.getVictoryPointCount()` (settlements, cities, and
Victory Point dev cards) with `+2` for Longest Road and `+2` for Largest Army.

A player wins as soon as they have at least 10 victory points on their own turn; reaching 10 on another player's
turn waits until the start of that player's own turn. Once a winner is set, every player action is blocked.

TC125–TC132 were committed as TC79–TC86 and later listed as TC111–TC118; they were renumbered here because Story 6
already uses TC79–TC115.

### Steps 2–3: Catalog types and boundary values

#### Intervals

| Input / state | Interval | LOW − 1 | LOW | HIGH | HIGH + 1 |
|---|---|---|---|---|---|
| longest road segments | [0, 15] | -1 (impossible) | 0 → TC175 (manual setup) | 4 → TC125 (below 5) | 5 → TC125 (earns card) |
| knights played | [0, …] | -1 (impossible) | 0 | 2 → TC128 (below 3) | 3 → TC128 (earns card) |
| victory points to win | [0, …] | -1 (impossible) | 0 → TC175 | 9 → TC130 (not won) | 10 → TC130, TC131 (wins) |

#### Cases

| Case | Values tested | Why |
|---|---|---|
| longest road tie / steal | tie at holder's length → TC126 (keeps); strictly greater than holder → TC126 (transfers) | card transfers only on strictly longer road |
| broken road | holder's road split by opponent settlement: sole 5+ opponent → TC127 (transfers); two or more others tied at 5+ → TC124 (cleared) | matches acceptance criterion 3 |
| largest army tie / steal | tie at holder's knights → TC129 (keeps); strictly more knights → TC129 (transfers) | card transfers only on strictly more knights |
| 10+ points turn timing | on own turn → TC130 (wins immediately); on another player's turn → TC131 (waits until own turn) | matches acceptance criterion 7 |
| game over lockout | turn, build, and robber actions → TC132; development card actions → TC123 (all throw `IllegalStateException`) | matches acceptance criterion 8 |
| development card win | VP card bought at 9 VP → TC119 (wins immediately); 3rd Knight at 8 VP with Largest Army → TC120 (wins immediately) | buying a VP card or earning Largest Army can cross 10 VP on the current player's turn |
| free road longest road & win | `placeFreeRoad` extends road from 4 to 5 → TC121 (awards card); reaches 10 VP → TC122 (wins immediately) | `placeFreeRoad` must recalculate Longest Road and check win like `buildRoad` |

### Methods under test: `getLongestRoadHolder()`, `getLargestArmyHolder()`, `getVictoryPointCount(PlayerColor)`, `getWinner()`, and turn/build actions

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC125 | Player reaches a continuous road of 4 vs 5 segments | At 4: holder is empty, +0 VP; at 5: holder is that player, +2 VP | :white_check_mark: |
| TC126 | Current holder has road length 5; opponent ties at 5, then reaches 6 | Tie at 5: holder keeps card; at 6: opponent takes card (+2 VP each) | :white_check_mark: |
| TC127 | Opponent places a settlement breaking holder's road | Longest road is given to opponent and wins | :white_check_mark: |
| TC128 | Player plays 2 vs. 3 Knight cards | At 2: holder is empty, +0 VP; at 3: holder is that player, +2 VP | :white_check_mark: |
| TC129 | Current holder has 3 knights; opponent ties at 3, then reaches 4 | Tie at 3: holder keeps card; at 4: opponent takes card (+2 VP each) | :white_check_mark: |
| TC130 | Current player reaches 9 VP vs 10 VP on their own turn | At 9: no winner; at 10: `winner` is current player | :white_check_mark: |
| TC131 | Another player reaches 10 VP on current player's turn, then turn passes to that player | Not winner during other player's turn; becomes `winner` at start of own turn if still ≥ 10 | :white_check_mark: |
| TC132 | Game already has a winner; `endTurn()`, `rollDice()`, `buildRoad(...)`, `buildSettlement(...)`, `buildCity(...)`, `discard(...)`, `moveRobber(...)`, or `steal(...)` called | Each throws `IllegalStateException` with message `"Game is over; WHITE has already won"` | :white_check_mark: |
| TC119 | Current player has 9 VP and buys a Victory Point dev card on their own turn | Total becomes 10 VP; `winner` is current player; deck decreases by 1 | :white_check_mark: |
| TC120 | Current player has 8 VP and plays 3rd Knight to earn Largest Army on their own turn | Largest Army awarded (+2 VP); total becomes 10 VP; `winner` is current player | :white_check_mark: |
| TC121 | `placeFreeRoad` extends player's continuous road from 4 to 5 segments (below 10 VP) | Longest Road awarded to player (+2 VP); no winner yet | :white_check_mark: |
| TC122 | `placeFreeRoad` extends player's continuous road from 4 to 5 segments and brings total to 10 VP | Longest Road awarded (+2 VP); total becomes 10 VP; `winner` is current player | :white_check_mark: |
| TC123 | Game already has a winner; buying or playing dev cards | Throws `IllegalStateException`; deck and game state do not change | :white_check_mark: |
| TC124 | WHITE holds Longest Road (5); BLUE's settlement breaks it to 4 while BLUE and ORANGE are tied at 5 | Nobody holds Longest Road; WHITE drops from 4 to 2 VP; no winner | :white_check_mark: |

## Story 8: Manual placement (#48)

### Step 1: Methods and state

Manual mode uses the existing roll/color order and an empty board. A turn consists of a settlement and its
attached road. Pair order is A,B,C,C,B,A or A,B,C,D,D,C,B,A. Only second settlements pay starting resources,
immediately and once. Normal actions wait until the final setup road, then resume with the first player.

The mode-selecting constructors use `(playerCount, setupMode, random)` and
`(playerCount, setupMode, random, dice)`. TC133–TC138 cover their existing input boundaries and beginner behavior.

### Steps 2–3: Catalog types and boundaries

| Input/state | Catalog | Values |
|---|---|---|
| player count | Interval [3,4] | 2, 3, 4, 5 |
| mode | Enumeration | BEGINNER, MANUAL |
| mode/random/dice/color | Pointer | Null versus valid |
| colors picked | Count | 0, N-1, N |
| completed setup pairs | Count | 0, N-1, N, N+1, 2N-1, 2N |
| setup step | State | COLORS, SETTLEMENT, ROAD, COMPLETE |
| actor | State | Active, other picked color, unpicked color |
| placement location | Interval/state | Invalid bounds, occupied, adjacent, disconnected, earlier own settlement |
| adjacent resources | Collection | First versus second settlement; duplicate types; desert; one-hex corner |
| rejected action | State | Before setup, wrong step/player/location, after completion; retry preserves state |
| normal actions | State | Both pending setup steps versus completed setup |

### Step 4: Cases

| ID | Method / state | Expected output | Implemented? |
|---|---|---|---|
| TC133 | `GameSession(...)`: MANUAL mode; 3 or 4 players; before color selection | Manual mode for 3 and 4 players starts with an empty board and full bank and development deck | :white_check_mark: |
| TC134 | `GameSession(...)`: MANUAL mode; player count 2 or 5 | Manual mode rejects player counts 2 and 5 | :white_check_mark: |
| TC135 | `GameSession(...)`: Null setup mode | Session rejects a null setup mode | :white_check_mark: |
| TC136 | `GameSession(...)`: MANUAL mode; null Random | Manual session rejects a null Random | :white_check_mark: |
| TC137 | `GameSession(...)`: MANUAL mode; null injected dice | Manual session rejects null injected dice | :white_check_mark: |
| TC138 | `GameSession(...)`: Explicit BEGINNER mode versus the legacy constructor | Explicit and legacy beginner constructors preserve the original board and resource stars | :white_check_mark: |
| TC139 | `pickColor(color), getAvailableColors()`: MANUAL mode; all 3/4 colors picked in roll order | Manual color selection creates full player supplies without placing pieces or paying cards | :white_check_mark: |
| TC140 | `pickColor(color), getAvailableColors()`: Three-player game; attempt to pick RED | Three-player manual setup rejects red without changing the available colors | :white_check_mark: |
| TC141 | `getSetupStep(), getSetupRound() and setup-spot queries`: No colors picked; starting roll not yet performed | Before the starting roll, manual setup reports COLORS, round 0 and no legal placements | :white_check_mark: |
| TC142 | `getSetupStep(), getSetupRound() and setup-spot queries`: One color still unpicked | While one color remains to be picked, setup stays in COLORS with no legal placements | :white_check_mark: |
| TC143 | `getSetupStep(), getSetupRound() and setup-spot queries`: All colors picked; zero setup pairs placed | After the final color is picked, the first player receives round-one settlement spots | :white_check_mark: |
| TC144 | `placeSetupSettlement(color, nodeId)`: Round 1; active WHITE places settlement 0 | First settlement uses one piece, earns one point and keeps the same player waiting for its attached road | :white_check_mark: |
| TC145 | `getSetupStep(), getSetupRound() and setup-spot queries`: BEGINNER mode; all colors picked | Beginner color selection completes setup without requiring manual placements | :white_check_mark: |
| TC146 | `placeSetupRoad(color, edgeId)`: Three players; all six settlement/road pairs in forward/reverse order | Three-player placement follows A B C C B A through both round boundaries and returns normal play to A | :white_check_mark: |
| TC147 | `placeSetupRoad(color, edgeId)`: Four players; all eight settlement/road pairs in forward/reverse order | Four-player placement follows A B C D D C B A through both round boundaries and returns normal play to A | :white_check_mark: |
| TC148 | `placeSetupSettlement(color, nodeId)`: Second settlement 29 grants duplicate resources; duplicate attempt and following road | Second settlement pays duplicate resources immediately and does not pay again on retry or road placement | :white_check_mark: |
| TC149 | `placeSetupSettlement(color, nodeId)`: Second settlement at node 33 beside the desert | Second settlement beside the desert pays only the two producing adjacent hexes | :white_check_mark: |
| TC150 | `placeSetupSettlement(color, nodeId)`: Second settlement at outer corner 53 | Second settlement at an outer corner pays exactly one adjacent resource | :white_check_mark: |
| TC151 | `pickColor(color), getAvailableColors()`: Null color before the starting roll | Null color before the starting roll is rejected before state validation | :white_check_mark: |
| TC152 | `pickColor(color), getAvailableColors()`: Null color while colors are being picked | Null color while colors are being picked preserves all setup state | :white_check_mark: |
| TC153 | `pickColor(color), getAvailableColors()`: Null color after all colors are picked | Null color after color selection is rejected before state validation | :white_check_mark: |
| TC154 | `placeSetupSettlement(color, nodeId)`: First settlement pending; null actor | Null setup-settlement player is rejected without mutation | :white_check_mark: |
| TC155 | `placeSetupSettlement(color, nodeId)`: WHITE active; BLUE attempts settlement placement | Out-of-turn setup settlement is rejected without mutation | :white_check_mark: |
| TC156 | `placeSetupSettlement(color, nodeId)`: Three-player game; unpicked RED attempts settlement placement | Unpicked red cannot place a settlement in a three-player setup | :white_check_mark: |
| TC157 | `placeSetupSettlement(color, nodeId)`: No colors chosen; settlement attempted | Settlement placement before color selection is rejected without mutation | :white_check_mark: |
| TC158 | `placeSetupSettlement(color, nodeId)`: WHITE settlement placed; its required road still pending | Second settlement attempt while a road is pending preserves the first settlement | :white_check_mark: |
| TC159 | `placeSetupSettlement(color, nodeId)`: Manual setup complete; another settlement attempted | Completed manual setup rejects further initial settlement placement | :white_check_mark: |
| TC160 | `placeSetupSettlement(color, nodeId)`: BEGINNER mode complete; manual settlement attempted | Beginner mode rejects manual settlement placement | :white_check_mark: |
| TC161 | `placeSetupRoad(color, edgeId)`: Manual setup complete; another initial road attempted | Completed manual setup rejects further initial road placement | :white_check_mark: |
| TC162 | `placeSetupRoad(color, edgeId)`: BEGINNER mode complete; manual road attempted | Beginner mode rejects manual road placement | :white_check_mark: |
| TC163 | `placeSetupSettlement(color, nodeId)`: BLUE attempts node -1 or 54, then legal node 2 | Invalid settlement IDs -1 and 54 preserve state and allow a legal retry | :white_check_mark: |
| TC164 | `placeSetupSettlement(color, nodeId)`: BLUE attempts occupied node 0, then legal node 2 | Occupied settlement node preserves state and allows a legal retry | :white_check_mark: |
| TC165 | `placeSetupSettlement(color, nodeId)`: BLUE attempts adjacent node 1 or 8, then legal node 2 | Adjacent settlement nodes preserve state and allow a legal retry | :white_check_mark: |
| TC166 | `placeSetupRoad(color, edgeId)`: First settlement still pending; road attempted | Road placement before a settlement is rejected without mutation | :white_check_mark: |
| TC167 | `placeSetupRoad(color, edgeId)`: WHITE settlement 0 pending; null road actor | Null setup-road player is rejected without losing the pending settlement | :white_check_mark: |
| TC168 | `placeSetupRoad(color, edgeId)`: WHITE settlement 0 pending; BLUE attempts its road | Out-of-turn setup road is rejected without losing the pending settlement | :white_check_mark: |
| TC169 | `placeSetupRoad(color, edgeId)`: Second-settlement payout made; road ID -1 or 72, then legal retry | Invalid road IDs -1 and 72 preserve the second-settlement payout and allow retry | :white_check_mark: |
| TC170 | `placeSetupRoad(color, edgeId)`: Second-settlement payout made; occupied road 0, then legal retry | Occupied setup road preserves the second-settlement payout and allows retry | :white_check_mark: |
| TC171 | `placeSetupRoad(color, edgeId)`: Second-settlement payout made; disconnected empty road 71, then legal retry | Disconnected empty setup road preserves the second-settlement payout and allows retry | :white_check_mark: |
| TC172 | `placeSetupRoad(color, edgeId)`: Second settlement 29 pending; attempted road touches only the earlier own settlement 4 | Road touching an earlier own settlement is rejected without losing the current settlement or payout | :white_check_mark: |
| TC173 | `normal roll, build, card, robber and end-turn actions`: Every normal action attempted during SETTLEMENT and ROAD steps | Normal actions are rejected during both setup steps without changing cards, pieces or turn state | :white_check_mark: |
| TC174 | `normal roll, build, card, robber and end-turn actions`: Final setup road complete; first player rolls 6, buys a road and ends turn | Completed setup permits normal production, a paid road, and turn advancement without another setup payout | :white_check_mark: |
| TC175 | `getVictoryPointCount(color), getPublicVictoryPointCount(color) and award/winner queries`: Manual colors chosen; no settlements or roads placed yet | 0 public/total points per player; empty Longest Road/Largest Army holders and winner | :white_check_mark: |

## Story 9: Harbor and maritime trading

`trade(HarborType harborType, ResourceCardType giveResource, ResourceCardType receiveResource)` executes a 4:1 bank
trade (`HarborType.NONE`), a 3:1 generic harbor trade (`HarborType.GENERIC_THREE_FOR_ONE`), or a 2:1 resource
harbor trade (`*_TWO_FOR_ONE`) for the current player.

### Steps 2–3: Catalog types and boundary values

#### Intervals

| Input / state | Interval | LOW − 1 | LOW | HIGH | HIGH + 1 |
|---|---|---|---|---|---|
| offered cards vs. rate `R` (`4`, `3`, `2`) | `[R, ...]` | `R - 1` → TC183 (throws, unchanged) | `R` → TC176, TC177, TC178–TC182 (exact cost) | — | `R + 1` → TC184 (keeps remainder) |
| requested resource in bank | `[1, ...]` | `0` → TC189 (throws, unchanged) | `≥ 1` (normal bank supply) → TC176 | — | — |

#### Cases

| Input / state | Values tested | Why |
|---|---|---|
| `harborType` | `NONE` (4:1) → TC176; `GENERIC_THREE_FOR_ONE` (3:1) → TC177; all five `*_TWO_FOR_ONE` (2:1) → TC178–TC182 | Covers every maritime and harbor rate |
| harbor ownership | owned settlement → TC177, TC178; owned city → TC179; opponent building on harbor → TC186 (throws); unowned → TC185 (throws) | Enforces harbor ownership via `GameBoard` |
| offered resource vs. 2:1 harbor | matching resource → TC178; different resource → TC187 (throws) | 2:1 resource harbors apply only to their matching resource |
| arguments | `null` (`harborType`, `giveResource`, `receiveResource`) → TC188 (throws); `giveResource == receiveResource` → TC190 (throws) | Rejects null or identical give/receive types |
| turn & game state | before rolling → TC191 (throws); pending robber (`MOVE`) → TC192 (throws); pending free roads → TC193 (throws); game already won → TC194 (throws) | Enforces Story 9 turn and winner preconditions |

### Method under test: `trade(HarborType harborType, ResourceCardType giveResource, ResourceCardType receiveResource)`

|      | State of the System | Expected output | Implemented? |
|------|---------------------|-----------------|--------------|
| TC176 | Rolled, no pending robber/free road, no winner, `harborType = NONE`, active player has 4 `LUMBER`, bank has `ORE` | 4 `LUMBER` deposited to bank, 1 `ORE` withdrawn from bank to active player | :white_check_mark: |
| TC177 | Active player has settlement on `GENERIC_THREE_FOR_ONE` node `1`, `harborType = GENERIC_THREE_FOR_ONE`, 3 `BRICK`, bank has `WOOL` | 3 `BRICK` deposited to bank, 1 `WOOL` withdrawn from bank to active player | :white_check_mark: |
| TC178 | Active player has settlement on `GRAIN_TWO_FOR_ONE` node `3`, `harborType = GRAIN_TWO_FOR_ONE`, 2 `GRAIN`, bank has `ORE` | 2 `GRAIN` deposited to bank, 1 `ORE` withdrawn from bank to active player | :white_check_mark: |
| TC179 | Active player has city on `ORE_TWO_FOR_ONE` node `14`, `harborType = ORE_TWO_FOR_ONE`, 2 `ORE`, bank has `GRAIN` | 2 `ORE` deposited to bank, 1 `GRAIN` withdrawn from bank to active player | :white_check_mark: |
| TC180 | Active player has settlement on `LUMBER_TWO_FOR_ONE` node `17`, `harborType = LUMBER_TWO_FOR_ONE`, 2 `LUMBER`, bank has `BRICK` | 2 `LUMBER` deposited to bank, 1 `BRICK` withdrawn from bank to active player | :white_check_mark: |
| TC181 | Active player has settlement on `BRICK_TWO_FOR_ONE` node `28`, `harborType = BRICK_TWO_FOR_ONE`, 2 `BRICK`, bank has `WOOL` | 2 `BRICK` deposited to bank, 1 `WOOL` withdrawn from bank to active player | :white_check_mark: |
| TC182 | Active player has settlement on `WOOL_TWO_FOR_ONE` node `45`, `harborType = WOOL_TWO_FOR_ONE`, 2 `WOOL`, bank has `LUMBER` | 2 `WOOL` deposited to bank, 1 `LUMBER` withdrawn from bank to active player | :white_check_mark: |
| TC183 | `harborType = NONE`, active player has `R - 1` (3) `LUMBER` | Throws `IllegalStateException`; player hand and bank counts unchanged | :white_check_mark: |
| TC184 | `harborType = NONE`, active player has `R + 1` (5) `LUMBER`, bank has `ORE` | 4 `LUMBER` deposited to bank, 1 `ORE` given to player; player keeps 1 `LUMBER` | :white_check_mark: |
| TC185 | Active player has no building on `GENERIC_THREE_FOR_ONE`, calls `trade(GENERIC_THREE_FOR_ONE, BRICK, WOOL)` | Throws `IllegalStateException`; player hand and bank unchanged | :white_check_mark: |
| TC186 | Opponent `BLUE` has settlement on `GRAIN_TWO_FOR_ONE` node `3`; active `WHITE` calls `trade(GRAIN_TWO_FOR_ONE, GRAIN, ORE)` | Throws `IllegalStateException`; player hand and bank unchanged | :white_check_mark: |
| TC187 | Active player owns `GRAIN_TWO_FOR_ONE`, has 2 `LUMBER`, calls `trade(GRAIN_TWO_FOR_ONE, LUMBER, ORE)` | Throws `IllegalArgumentException`; player hand and bank unchanged | :white_check_mark: |
| TC188 | Any of `harborType`, `giveResource`, or `receiveResource` is `null` | Throws `IllegalArgumentException`; player hand and bank unchanged | :white_check_mark: |
| TC189 | Bank has `0` of `receiveResource` | Throws `IllegalStateException`; player hand and bank unchanged | :white_check_mark: |
| TC190 | `giveResource` equals `receiveResource` (e.g., `LUMBER` and `LUMBER`) | Throws `IllegalArgumentException`; player hand and bank unchanged | :white_check_mark: |
| TC191 | Active player has not rolled yet this turn | Throws `IllegalStateException`; player hand and bank unchanged | :white_check_mark: |
| TC192 | Pending robber action (`RobberStep.MOVE`) | Throws `IllegalStateException`; player hand and bank unchanged | :white_check_mark: |
| TC193 | Pending free roads (`freeRoadsRemaining > 0`) | Throws `IllegalStateException`; player hand and bank unchanged | :white_check_mark: |
| TC194 | Game already has a `winner` | Throws `IllegalStateException`; player hand and bank unchanged | :white_check_mark: |

## Story 10: Player-to-player resource trading (#51)

### Step 1: Public methods and state

`offerTrade(from, partner, offered, requested)` proposes terms without transferring cards.
`getPendingTrade()` returns an optional immutable `TradeOffer` that identifies that exact offer.
`acceptTrade(partner, offer)`, `declineTrade(partner, offer)`, and `cancelTrade(from, offer)` require the pending
identity and authorized player. Acceptance revalidates turn state and both complete hands before an exchange;
decline/cancel move no cards. Closed identities cannot accept a replacement offer. One pending offer blocks
other turn commands. Trading never uses the bank or development deck.

Story 10 uses TC300–TC352 to leave a separate range for the concurrently developed Story 9 cases.
Payload validation is also covered by `TradeOffer.md` TC1–TC20. Quantities are Integers, and the resource enum
excludes development cards. UI zeroes mean omitted entries, while a domain entry must be positive.

### Steps 2–3: Types and boundaries

| Input/state | Catalog | Values |
|---|---|---|
| trading state | State | Color selection; both manual placement steps; before roll; normal turn; after win |
| pending effect | State | Robber DISCARD/MOVE/STEAL; free roads; another player offer; none |
| actors | Pointer/enumeration | Null; active player; selected partner; third player; absent color; self |
| supplied quantity | Interval/count | Held 0; give 1; exactly held; one more; Integer.MAX_VALUE |
| exchange | Collection | Single type; multiple types; unequal ratios; full validation before mutation |
| offer identity | State | None; pending; identical unsubmitted object; accepted/declined/cancelled; replacement |
| response | State | Correct actor; wrong actor; null actor; null offer; repeated response |
| hand affordability | State | Both enough; giver depleted after offer; partner short/zero; later resource short |
| lifecycle | State | Decline/cancel; revise; repeated trade; build/purchase/end after closing |
| unrelated state | Invariant | Bank/deck/other players/pieces/points/current player/turn flags unchanged by exchange |

### Step 4: Cases

| ID | Method / state | Expected output | Implemented? |
|---|---|---|---|
| TC300 | `getPendingTrade()`: No offer before colors or after a normal roll | Empty Optional in both states | :white_check_mark: |
| TC301 | `offerTrade(...)`: Rolled WHITE offers 1 BRICK to BLUE for 1 LUMBER | Exact pending offer; both hands, bank, deck, pieces, points and turn unchanged | :white_check_mark: |
| TC302 | `offerTrade(...)`: BLUE offers to ORANGE while WHITE is the active player | IllegalStateException; no pending offer and all game state unchanged | :white_check_mark: |
| TC303 | `offerTrade(...)`: WHITE selects unpicked RED in a three-player game | IllegalArgumentException; no pending offer and all game state unchanged | :white_check_mark: |
| TC304 | `offerTrade(...)`: Null offering player | IllegalArgumentException; no pending offer and all game state unchanged | :white_check_mark: |
| TC305 | `offerTrade(...)`: Null trading partner | IllegalArgumentException; no pending offer and all game state unchanged | :white_check_mark: |
| TC306 | `offerTrade(...)`: WHITE selects WHITE as partner | IllegalArgumentException; no pending offer and all game state unchanged | :white_check_mark: |
| TC307 | `offerTrade(...)`: WHITE holds 2 BRICK and offers 3 | IllegalStateException; no pending offer, unchanged hands and bank | :white_check_mark: |
| TC308 | `offerTrade(...)`: WHITE holds 0 BRICK and offers 1 | IllegalStateException; no pending offer, unchanged hands and bank | :white_check_mark: |
| TC309 | `offerTrade(...)`: WHITE holds 2 BRICK and offers Integer.MAX_VALUE | IllegalStateException; no pending offer, unchanged hands and bank | :white_check_mark: |
| TC310 | `offerTrade(...)`: Normal game before colors are picked | IllegalStateException; no pending offer or state change | :white_check_mark: |
| TC311 | `offerTrade(...)`: Manual SETTLEMENT or ROAD step | IllegalStateException; setup and all resources preserved | :white_check_mark: |
| TC312 | `offerTrade(...)`: Colors picked but current player has not rolled | IllegalStateException; rolled flag false and hands unchanged | :white_check_mark: |
| TC313 | `offerTrade(...)`: DISCARD, MOVE or STEAL required after a seven | IllegalStateException; required robber step and state unchanged | :white_check_mark: |
| TC314 | `offerTrade(...)`: Mature Road Building card played; two free roads remain | IllegalStateException; free-road placement stays pending | :white_check_mark: |
| TC315 | `offerTrade(...)`: WHITE has reached ten points | IllegalStateException; winner, resources and deck unchanged | :white_check_mark: |
| TC316 | `offerTrade(...)`: A valid offer is already pending; attempt another | IllegalStateException; original offer identity and all state preserved | :white_check_mark: |
| TC317 | `normal roll/build/card/robber/end-turn commands`: Every normal roll/build/card/robber/end-turn action during an offer | All commands reject; pending offer and full state preserved | :white_check_mark: |
| TC318 | `acceptTrade(...)`: BLUE accepts WHITE offer of 1 BRICK for 1 LUMBER | Exact exchange, closed offer; bank/deck/others/pieces/points/turn unchanged | :white_check_mark: |
| TC319 | `acceptTrade(...)`: Exactly 2 BRICK + 1 WOOL exchanged for 1 LUMBER + 1 GRAIN | All agreed resources move; no resource is transferred twice | :white_check_mark: |
| TC320 | `acceptTrade(...)`: Offering player WHITE or third player ORANGE attempts acceptance | IllegalStateException; pending offer and both hands preserved | :white_check_mark: |
| TC321 | `acceptTrade(...)`: Null accepting player | IllegalArgumentException; original pending offer and all state preserved | :white_check_mark: |
| TC322 | `acceptTrade(...)`: Null offer identity | IllegalArgumentException; original pending offer and all state preserved | :white_check_mark: |
| TC323 | `acceptTrade(...)`: Caller supplies terms that were never proposed | IllegalStateException; no cards move and no pending offer appears | :white_check_mark: |
| TC324 | `acceptTrade(...)`: Same offer accepted twice | Second call throws; hands remain at their values after the first exchange | :white_check_mark: |
| TC325 | `acceptTrade(...)`: New object has identical terms to the pending offer | IllegalStateException; consent belongs only to the exact pending offer | :white_check_mark: |
| TC326 | `acceptTrade(...)`: After proposal, WHITE BRICK falls from 2 to 0 in a collaborator fixture | IllegalStateException; neither hand changes and offer remains cancellable | :white_check_mark: |
| TC327 | `acceptTrade(...)`: BLUE has 2 LUMBER; requested amount is 3 | Proposal moves nothing; acceptance throws and preserves both hands | :white_check_mark: |
| TC328 | `acceptTrade(...)`: Offer includes two resource types; one becomes unavailable | No partial transfer of any earlier valid resource; pending offer retained | :white_check_mark: |
| TC329 | `declineTrade(...)`: BLUE declines a pending offer | Offer closes; hands and all other state unchanged | :white_check_mark: |
| TC330 | `declineTrade(...)`: A player other than the authorized responder | IllegalStateException; exact pending offer and full state preserved | :white_check_mark: |
| TC331 | `declineTrade(...)`: Null responding player | IllegalArgumentException; exact pending offer and full state preserved | :white_check_mark: |
| TC332 | `declineTrade(...)`: Null offer identity | IllegalArgumentException; exact pending offer and full state preserved | :white_check_mark: |
| TC333 | `declineTrade(...)`: Same offer is already closed | Repeated response and later acceptance throw without changing state | :white_check_mark: |
| TC334 | `cancelTrade(...)`: WHITE cancels a pending offer | Offer closes; hands and all other state unchanged | :white_check_mark: |
| TC335 | `cancelTrade(...)`: A player other than the authorized responder | IllegalStateException; exact pending offer and full state preserved | :white_check_mark: |
| TC336 | `cancelTrade(...)`: Null responding player | IllegalArgumentException; exact pending offer and full state preserved | :white_check_mark: |
| TC337 | `cancelTrade(...)`: Null offer identity | IllegalArgumentException; exact pending offer and full state preserved | :white_check_mark: |
| TC338 | `cancelTrade(...)`: Same offer is already closed | Repeated response and later acceptance throw without changing state | :white_check_mark: |
| TC339 | `offerTrade(...)`: Old offer cancelled; different terms submitted to same partner | Old token cannot accept new terms; new token exchanges only revised quantities | :white_check_mark: |
| TC340 | `offerTrade(...), acceptTrade(...), buildRoad(...), buyDevelopmentCard(), endTurn()`: WHITE trades, builds a road, trades again, buys a card and ends turn | Both exchanges succeed; normal actions resume without consuming the turn | :white_check_mark: |
| TC341 | `offerTrade(...)`: Offered map explicitly includes zero BRICK | IllegalArgumentException; UI must omit zero-valued types | :white_check_mark: |
| TC342 | `acceptTrade(...)`: After publication BLUE has 0 requested LUMBER | IllegalStateException; both hands unchanged and cancellation still possible | :white_check_mark: |
| TC343 | `acceptTrade(...)`: Request Integer.MAX_VALUE LUMBER while BLUE holds 2 | Proposal sums nothing; acceptance throws and preserves all counts | :white_check_mark: |
| TC344 | `offerTrade(...), acceptTrade(...), buildRoad(...), buyDevelopmentCard(), endTurn()`: Four-player game; RED is a participating partner | RED may accept; current WHITE turn remains active | :white_check_mark: |
| TC345 | `acceptTrade(...)`: Colors not picked; a response is attempted in an ineligible turn | IllegalStateException with the turn-state reason; no transfer or pending offer | :white_check_mark: |
| TC346 | `acceptTrade(...)`: Manual settlement still pending; a response is attempted in an ineligible turn | IllegalStateException with the turn-state reason; no transfer or pending offer | :white_check_mark: |
| TC347 | `acceptTrade(...)`: Before rolling; a response is attempted in an ineligible turn | IllegalStateException with the turn-state reason; no transfer or pending offer | :white_check_mark: |
| TC348 | `acceptTrade(...)`: Robber movement still pending; a response is attempted in an ineligible turn | IllegalStateException with the turn-state reason; no transfer or pending offer | :white_check_mark: |
| TC349 | `acceptTrade(...)`: Free roads still pending; a response is attempted in an ineligible turn | IllegalStateException with the turn-state reason; no transfer or pending offer | :white_check_mark: |
| TC350 | `acceptTrade(...)`: Winner already declared; a response is attempted in an ineligible turn | IllegalStateException with the turn-state reason; no transfer or pending offer | :white_check_mark: |
| TC351 | `acceptTrade(...)`: Offered BRICK and WOOL; independently deplete either type to 0 after proposal | IllegalStateException before any transfer, regardless of map iteration order; exact pending offer retained | :white_check_mark: |
| TC352 | `acceptTrade(...)`: Wrong responder WHITE or ORANGE holds the requested LUMBER; all affordability checks would pass | IllegalStateException because only BLUE may accept; pending offer and every hand remain unchanged | :white_check_mark: |
