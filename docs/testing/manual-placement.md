# Story 8 desktop checks

Run `./gradlew run`. Repeat manual setup for 3 and 4 players, in English and Spanish.

| Flow | Check |
|---|---|
| New game | Start is disabled until a player count is selected. Manual and Beginner both become available with a valid count. Manual starts with no buildings, roads or stars; terrain, number tokens, harbors and the robber stay in their existing positions. |
| Roll and pick | Every player's two dice and all tie rerolls appear before color selection. Red is absent for three players. Manual color buttons do not claim resources or positions. The scrolling sidebar keeps long roll histories and choices reachable. |
| First settlement | The prompt names the active color and round. Only empty intersections obeying distance are highlighted; no road connection is required. Placing one uses a settlement, adds one point and grants no resources. |
| Attached road | The same player must place a road. Highlight only empty edges touching the settlement just placed. The road uses a piece but costs no resources. Roll, build, buy/play cards and end-turn controls are absent during setup. |
| Snake order | Follow A,B,C,C,B,A for three players or A,B,C,D,D,C,B,A for four. The last player places two consecutive pairs, switching from round one to round two after their first road. |
| Second settlement | Payout happens immediately, before the road. Show one resource per producing adjacent hex, including duplicate types, and none for desert. Update bank counts and the second-settlement star. The following road never pays again. |
| Invalid location | Unhighlighted locations do nothing. A rejected placement preserves the existing settlement, payout, supplies and active player, and legal locations remain available for retry. |
| Finish | The last road opens the normal board, with A to roll. Everyone has two points and 3 settlements, 4 cities and 13 roads left. The deck still has 25 cards. Normal production, paid building and end turn work. |
| Beginner regression | Beginner mode skips manual placement, uses its original preplaced pieces/resource stars, pays on color selection and starts with two points and the existing resource cards. |
| Leave setup | Cancel returns home. Closing the window opens the existing quit confirmation; Keep playing preserves the current placement and highlights. |

For a repeatable three-player setup, choose WHITE, BLUE, ORANGE in roll order, then place:

| Player | Settlement | Attached road |
|---|---|---|
| WHITE | 19 | 25 |
| BLUE | 44 | 52 |
| ORANGE | 13 | 15 |
| ORANGE | 42 | 58 |
| BLUE | 40 | 56 |
| WHITE | 35 | 37 |

White starts normal play with one lumber, one wool and one ore. A roll of six produces one brick at White's
first settlement, making road 24 affordable. This flow is also covered by F8 using real seeded dice and bank
payments. For four players, insert RED at node 10/road 13 before the turn-around and node 29/road 41 after it.

## Verification

Temporary JavaFX desktop checks exercised the actual home/setup screens, every starting roll and color choice,
both placement rounds, duplicate-resource displays, quit/Keep playing confirmation, the handoff to normal play
and end turn for both player counts and both languages. Beginner mode was checked in both languages. Screenshots were inspected for the
empty placement screen and the second-round payout prompt. Unit and F8 integration tests run in `./gradlew build`.
