Feature: F6 Buy and play development cards
  As a Catan player, I want to buy development cards and play them on later turns,
  so that I can move the robber, build free roads, gain resources, or earn hidden points.

  Scenario: Pay for the top card and wait until a later turn to play it
    Given a development-card game with KNIGHT on top and WHITE ready to buy
    When WHITE buys the top development card
    Then the development deck has 24 cards left and WHITE holds 1 KNIGHT
    And the purchase returns one ore, wool, and grain to the bank
    When WHITE tries to play the newly bought Knight
    Then the Knight is retained and the robber has not moved

  Scenario: Play a Knight before rolling without making anyone discard
    Given a development-card game with a mature KNIGHT for WHITE
    And the development-card players collect enough resources to exceed seven
    When WHITE plays the mature Knight before rolling
    Then the Knight counts toward the army and nobody owes discards
    When WHITE resolves the Knight by moving to hex 2 and robbing ORANGE
    Then the Knight has transferred one card and rolling is still available

  Scenario Outline: Year of Plenty takes two cards from the bank
    Given a development-card game with a mature YEAR_OF_PLENTY for WHITE
    When WHITE uses Year of Plenty to take ORE and <second>
    Then WHITE gains exactly those two bank resources
    And the development deck has 24 cards left and WHITE holds 0 YEAR_OF_PLENTY

    Examples:
      | second |
      | ORE    |
      | WOOL   |

  Scenario: Monopoly transfers every opponent's chosen resource
    Given a development-card game with a mature MONOPOLY for WHITE
    When WHITE uses Monopoly to collect ORE after rolling
    Then every opponent has given WHITE all their ore and the bank is unchanged
    And the development deck has 24 cards left and WHITE holds 0 MONOPOLY

  Scenario: Road Building places two connected roads for free before rolling
    Given a development-card game with a mature ROAD_BUILDING for WHITE
    When WHITE uses Road Building to place two legal roads
    Then WHITE has spent two road pieces and no resources
    And the development deck has 24 cards left and WHITE holds 0 ROAD_BUILDING

  Scenario: Victory Point cards count immediately and remain hidden
    Given a development-card game with VICTORY_POINT on top and WHITE ready to buy
    When WHITE buys the top development card
    Then WHITE has three total points and two public points
    And the development deck has 24 cards left and WHITE holds 1 VICTORY_POINT
