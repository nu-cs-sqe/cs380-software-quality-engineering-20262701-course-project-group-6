Feature: F4 Roll a 7: discard, move the robber, and steal
  As a Catan player,
  when a 7 is rolled I want players holding too many cards to discard half, and the roller to move the robber and
  steal a card, so that hoarding is risky and the leader can be slowed down.

  Everyone starts with 3 cards. Each 6 pays white 1 brick (hex 4) and orange 1 grain (hex 17), and nobody else.
  The robber starts on the desert (hex 9). Hex 2 touches only orange's settlement on corner 13.

  Scenario: Players with more than 7 cards discard half to the bank
    Given a 3-player robber game with turn order WHITE, BLUE, ORANGE and dice that roll 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 3, 4
    When the players roll and pass the dice 5 times
    And ORANGE rolls a 7
    Then WHITE must discard 4 cards
    And ORANGE must discard 4 cards
    When WHITE discards 4 BRICK
    And ORANGE discards 4 GRAIN
    Then WHITE has 4 cards in hand
    And ORANGE has 4 cards in hand
    And BLUE has 3 cards in hand
    And the bank holds 16 BRICK
    And the bank holds 15 GRAIN

  Scenario: The roller moves the robber and steals a card
    Given a 3-player robber game with turn order WHITE, BLUE, ORANGE and dice that roll 3, 4
    When WHITE rolls a 7
    And WHITE moves the robber to hex 2
    And WHITE steals from ORANGE
    Then the robber is on hex 2
    And WHITE has 4 cards in hand
    And ORANGE has 2 cards in hand

  Scenario: The robber's hex produces nothing
    Given a 3-player robber game with turn order WHITE, BLUE, ORANGE and dice that roll 3, 4, 3, 3
    When WHITE rolls a 7
    And WHITE moves the robber to hex 4
    And WHITE passes the dice
    And BLUE rolls a 6
    Then WHITE holds 1 BRICK
    And ORANGE holds 3 GRAIN

  Scenario: The roller cannot end the turn before moving the robber
    Given a 3-player robber game with turn order WHITE, BLUE, ORANGE and dice that roll 3, 4
    When WHITE rolls a 7
    And WHITE tries to pass the dice
    Then the robber action is rejected with the message "WHITE must finish with the robber before ending the turn"

  Scenario: The robber cannot stay on its hex
    Given a 3-player robber game with turn order WHITE, BLUE, ORANGE and dice that roll 3, 4
    When WHITE rolls a 7
    And WHITE tries to move the robber to hex 9
    Then the robber action is rejected with the message "The robber is already on tile 9"
    And the robber is on hex 9
