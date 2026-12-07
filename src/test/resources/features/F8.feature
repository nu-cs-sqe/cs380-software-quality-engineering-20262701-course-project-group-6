Feature: F8 Place starting settlements and roads manually
  As a Catan player, I want to choose my starting locations
  so that I can plan my opening before normal turns begin.

  Scenario: Complete manual setup for three players
    Given a manual game for 3 players with colors chosen in roll order
    Then manual setup starts with empty positions and full supplies
    When the players place these manual starting pairs:
      | color  | settlement | road |
      | WHITE  | 19         | 25   |
      | BLUE   | 44         | 52   |
      | ORANGE | 13         | 15   |
      | ORANGE | 42         | 58   |
      | BLUE   | 40         | 56   |
      | WHITE  | 35         | 37   |
    Then manual setup is complete with two pairs per player and WHITE ready to roll
    And manual players received these starting resources:
      | color  | LUMBER | WOOL | GRAIN | BRICK | ORE |
      | WHITE  | 1      | 1    | 0     | 0     | 1   |
      | BLUE   | 1      | 0    | 0     | 1     | 1   |
      | ORANGE | 0      | 0    | 2     | 0     | 1   |
    And manual resource totals agree with the bank
    When WHITE rolls a 6 after manual setup and builds road 24
    Then normal play advances to BLUE without another setup payout

  Scenario: Complete manual setup for four players
    Given a manual game for 4 players with colors chosen in roll order
    Then manual setup starts with empty positions and full supplies
    When the players place these manual starting pairs:
      | color  | settlement | road |
      | WHITE  | 19         | 25   |
      | BLUE   | 44         | 52   |
      | ORANGE | 13         | 15   |
      | RED    | 10         | 13   |
      | RED    | 29         | 41   |
      | ORANGE | 42         | 58   |
      | BLUE   | 40         | 56   |
      | WHITE  | 35         | 37   |
    Then manual setup is complete with two pairs per player and WHITE ready to roll
    And manual players received these starting resources:
      | color  | LUMBER | WOOL | GRAIN | BRICK | ORE |
      | WHITE  | 1      | 1    | 0     | 0     | 1   |
      | BLUE   | 1      | 0    | 0     | 1     | 1   |
      | ORANGE | 0      | 0    | 2     | 0     | 1   |
      | RED    | 2      | 0    | 1     | 0     | 0   |
    And manual resource totals agree with the bank
    When WHITE rolls a 6 after manual setup and builds road 24
    Then normal play advances to BLUE without another setup payout

  Scenario Outline: Reject an invalid second-round road and allow retry
    Given a manual game for 3 players with colors chosen in roll order
    When the players place these manual starting pairs:
      | color  | settlement | road |
      | WHITE  | 19         | 25   |
      | BLUE   | 44         | 52   |
      | ORANGE | 13         | 15   |
    And ORANGE places manual settlement 29
    And ORANGE tries manual road <edge>
    Then the manual placement is rejected without changing setup state or resources
    When ORANGE places manual road 34
    Then BLUE is the manual setup player in round 2
    And ORANGE still holds 2 lumber and 1 grain from the second settlement

    Examples:
      | edge |
      | -1   |
      | 72   |
      | 15   |
      | 16   |

  Scenario: Reject an adjacent settlement and allow retry
    Given a manual game for 3 players with colors chosen in roll order
    When WHITE places manual settlement 19
    And WHITE places manual road 25
    And BLUE tries manual settlement 18
    Then the manual placement is rejected without changing setup state or resources
    When BLUE places manual settlement 44
    And BLUE places manual road 52
    Then ORANGE is the manual setup player in round 1
