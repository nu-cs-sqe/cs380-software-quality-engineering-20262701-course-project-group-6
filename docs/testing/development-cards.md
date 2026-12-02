# Story 6 desktop checks

Run `./gradlew run`, start a beginner game, and finish the starting rolls and color choices.
Repeat the checks in English and Spanish. The turn panel and private hand scroll when the window is short.

| Flow | Check |
|---|---|
| Purchase | Before rolling, Buy is disabled. After rolling, missing ore/wool/grain produces an explanation. An affordable purchase reduces the deck by one and opens the private hand. The public message does not reveal the card type. |
| New card | Its held count increases, but its playable count stays zero until that player's next turn. Closing the hand does not use it. |
| Knight | Play before or after rolling. Other actions stay disabled until a highlighted hex is selected and any steal resolves. Nobody discards, including players with more than seven resources. Before-roll play leaves Roll available afterward. |
| Road Building | Click two highlighted edges. Each placement updates the board and pieces remaining without spending resources. Only available pieces/legal placements are offered. Other actions resume after the effect; Roll stays available if it was not used yet. |
| Year of Plenty | Only nonempty piles are offered, with bank counts. Two equal choices require two available cards. Cancel, Escape, or window close preserves the development card and resources. Confirm transfers exactly two cards. |
| Monopoly | Pick one resource; Cancel/window close preserves the card. Confirm takes every opponent's cards of that type without changing the bank. |
| Victory Point | Held cards immediately count in the private total. No Play button is shown for them. Public scores exclude these hidden points. |
| Turn limit | After playing, the other development-card Play buttons are disabled. A held old card can be played again on the player's next turn. Buying remains allowed after playing, provided the player has rolled and finished the effect. |

## Shared robber regression

1. Roll seven when at least one player holds more than seven resource cards.
2. With zero or too few selected, try the discard window's close control and Escape. The dialog must remain open.
3. Select exactly the required count and try closing again. Explicit **Discard** confirmation is still required.
4. While the discard dialog is open, close the main board window and choose **Keep playing**. Repeat and close
   the quit prompt instead. The same discard selection must remain open, with no resource or turn-state changes.
5. Confirm each player's discard, move the robber, and resolve any steal. The board must become enabled and
   **End turn** must become available.

The discard dialog blocks native window close requests as well as dialog close requests until confirmation.
Consuming only a dialog close event is insufficient: the native window can still close independently.

## Verification

Desktop JavaFX smoke checks on November 30, 2026 exercised all five card types in both languages, real board clicks,
purchase dialogs, before-roll control recovery, zero/one-card bank supply, resource-dialog cancellation, and the
mandatory-discard close regression. These checks used a temporary launcher with deterministic game preparation.
Domain boundaries are in `docs/bva/GameSession.md` and `docs/bva/Player.md`; automated integration scenarios are
in `F6.feature` and `F6Tests.java` and run with the full Gradle test suite.
