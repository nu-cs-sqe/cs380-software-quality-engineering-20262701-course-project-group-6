Feature: F10 Trade resources with another player
  As a player, I want to negotiate an exact resource exchange
  so that both participants can obtain cards they need.

  Scenario Outline: Accept an unequal multi-resource trade in a three or four player game
    Given a player-trading game for <players> players after rolling
    When WHITE proposes 2 BRICK and 1 GRAIN for BLUE's 1 LUMBER and 1 ORE
    Then the player offer is pending and no game state has changed
    When BLUE accepts the player offer
    Then exactly the agreed player resources have been exchanged
    And the bank, deck, other players, pieces, points and current turn are unchanged
    When BLUE tries to accept that player offer again
    Then the repeated response leaves the game unchanged

    Examples:
      | players |
      | 3       |
      | 4       |

  Scenario Outline: Decline or cancel without moving cards
    Given a player-trading game for 3 players after rolling
    When WHITE offers 1 BRICK for 1 ORE from BLUE
    Then the player offer is pending and no game state has changed
    When the player offer is <response>
    Then the offer is closed and all game state is unchanged
    When WHITE ends the turn after the closed offer
    Then BLUE can roll the next normal turn

    Examples:
      | response  |
      | declined  |
      | cancelled |

  Scenario: Reject an unaffordable offered quantity
    Given a player-trading game for 3 players after rolling
    When WHITE offers more BRICK than they hold to BLUE
    Then the rejected player offer leaves all game state unchanged

  Scenario: Reject partner shortage atomically and allow cancellation
    Given a player-trading game for 3 players after rolling
    When WHITE offers 1 BRICK for 2 ORE from BLUE
    Then the player offer is pending and no game state has changed
    When BLUE attempts the unaffordable player exchange
    Then the pending offer and all game state are unchanged
    When the player offer is cancelled
    Then the offer is closed and all game state is unchanged

  Scenario: Revising terms requires fresh acceptance
    Given a player-trading game for 3 players after rolling
    When WHITE offers 1 BRICK for 1 ORE from BLUE
    And WHITE cancels and replaces it with 2 BRICK for 1 ORE
    Then the old offer cannot accept the revised terms
    When BLUE accepts the player offer
    Then exactly the agreed player resources have been exchanged

  Scenario: Reject a player offer before rolling
    Given a player-trading game before rolling
    When WHITE tries to offer a player trade before rolling
    Then the rejected player offer leaves all game state unchanged

  Scenario: Reject a trade between the two inactive players
    Given a player-trading game for 3 players after rolling
    When BLUE offers a player trade to ORANGE during WHITE's turn
    Then the rejected player offer leaves all game state unchanged

  Scenario: Reject player trading after a winner
    Given a player-trading game with WHITE declared the winner
    When WHITE attempts another player offer
    Then the rejected player offer leaves all game state unchanged
