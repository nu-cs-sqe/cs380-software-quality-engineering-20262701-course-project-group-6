Feature: F7 Award special cards and win
  As a Catan player, I want the game to award Longest Road and Largest Army and to end as soon as someone reaches 10 victory points on their turn,
  so that there is a clear winner.

  Scenario: Longest Road requires at least 5 continuous segments and a strictly longer road to take it
    Given a started three-player game on WHITE's turn
    When WHITE has a continuous road of 4 segments and builds a 5th connected segment
    Then the Longest Road holder is NONE and WHITE has 2 victory points
    When WHITE builds a 5th connected segment
    Then the Longest Road holder is WHITE and WHITE has 4 victory points
    When BLUE builds a continuous road of 5 segments on BLUE's turn
    Then the Longest Road holder is WHITE and BLUE has 2 victory points
    When BLUE builds a 6th connected segment on BLUE's turn
    Then the Longest Road holder is BLUE and BLUE has 4 victory points and WHITE has 2 victory points

  Scenario: Breaking the holder's road updates Longest Road according to tie and 5-segment rules
    Given WHITE holds Longest Road with a 4-segment road on WHITE's turn
    When BLUE builds a settlement on node 33 splitting WHITE's road
    Then the Longest Road holder is NONE and WHITE has 2 victory points

  Scenario: Largest Army requires 3 played Knights and more Knights to take it
    Given a started three-player game on WHITE's turn
    When WHITE plays 2 Knights
    Then the Largest Army holder is NONE and WHITE has 2 victory points
    When WHITE plays a 3rd Knight
    Then the Largest Army holder is WHITE and WHITE has 4 victory points
    When BLUE plays 3 Knights on BLUE's turn
    Then the Largest Army holder is WHITE
    When BLUE plays a 4th Knight on BLUE's turn
    Then the Largest Army holder is BLUE and BLUE has 4 victory points and WHITE has 2 victory points

  Scenario: Reaching 10 victory points on your own turn wins immediately and blocks further actions
    Given WHITE has 9 victory points on WHITE's turn
    When WHITE upgrades a settlement to a city at node 19
    Then WHITE has 10 total points and 3 public points
    And the winner is WHITE
    And further actions by WHITE are rejected

  Scenario: Reaching 10 victory points on an opponent's turn waits until your own turn starts
    Given BLUE has 10 victory points during WHITE's turn
    Then the winner is NONE
    When WHITE ends the turn to BLUE
    Then the current player is BLUE
    And the winner is BLUE