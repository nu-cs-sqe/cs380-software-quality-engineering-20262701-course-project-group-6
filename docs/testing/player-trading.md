# Story 10 desktop checks

Run `./gradlew run`. Repeat player trading for 3 and 4 players in English and Spanish, including games that
finished manual placement. Use the resource cards available to the two participating players.

| Flow | Check |
|---|---|
| Eligibility | Trade with player is disabled before rolling, during robber/free-road actions, and after a winner. It is available after a normal roll and after an offer closes. |
| Partner | Only the other participating colors are listed. Three-player games never list red. |
| Terms | Choose whole-number quantities for all five resource types. Zero means omitted. Both sides need at least one card; the same type on both sides disables Propose. Controls do not display either remaining hand or development cards. |
| Preview | Show the exact give/request quantities in the selected language. Unequal ratios and multiple types are allowed. No cards move while editing or proposing. |
| Handoff | Propose replaces the editor with the selected partner's name and the two-way terms. The active color stays the initiator, and other turn actions are disabled. |
| Acceptance | The partner accepts; all agreed cards move once, totals refresh, and the same current turn continues. Bank piles, the deck, other players, pieces and points do not change. |
| Shortage | An unaffordable offered hand cannot create an offer. If the partner cannot supply the request, Accept shows a localized error, moves nothing, and leaves retry/decline/cancel available. |
| Decline/cancel | Decline and Cancel move no cards. Escape and the dialog window's close control also cancel, clear pending state, and restore turn controls. Closing the editor before proposing creates no offer. |
| Revision | Cancel, reopen, and enter new terms. The partner must review and accept the new offer. An old response cannot apply the revised offer. |
| Continue | Trade again, build, buy/play cards, or end the turn as normal. A closed response cannot exchange cards a second time. |

For the seeded F10 beginner game after a roll of six, WHITE can offer 2 BRICK and 1 GRAIN for BLUE's 1 LUMBER and
1 ORE. This exercises multiple resource types and a 3:2 ratio using cards obtained through normal setup and dice
production. F10 runs this exchange for both player counts and also covers declined/cancelled offers, both
participants' shortages, revised terms, repeated acceptance, inactive players, before-roll and after-win guards.
The winner fixture draws real development cards and pays for city/road/settlement builds using real bank/player
collaborators; no classes are mocked.

## Verification

Temporary JavaFX checks exercised the actual BoardView button and dialog controls in both languages and both
player counts: valid/overlapping/empty terms, acceptance, decline, Cancel, Escape, window close, two failed
acceptance attempts followed by cancellation, and restoration of turn controls. Further flows completed manual
setup and accepted a player exchange for both counts/languages. Winner, free-road and robber states disabled
the Trade button. Editor and response screenshots were inspected for wrapping and control visibility.

`./gradlew build` runs unit, F10 and existing integration tests, Checkstyle, SpotBugs, JaCoCo and PIT. Domain BVA
is `TradeOffer.md` TC1–TC20 and `GameSession.md` TC300–TC352. The case range leaves space for Story 9. Harbor
trading should retain the shared pending-action guard and the existing player-trading controls when merged.
