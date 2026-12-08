Feature: F9 Trade resources with harbors and the bank
  As a Catan player, I want to trade resource cards with harbors and the bank on my turn,
  so that I can convert excess resources into the cards I need.

  Scenario: Trade four matching cards with the bank without a harbor
    Given an F9 three-player game on WHITE's rolled turn with 4 LUMBER and no harbors
    When WHITE executes an F9 trade of "4 LUMBER" for "1 ORE" via NONE harbor
    Then after the F9 trade WHITE holds 0 LUMBER and 1 ORE
    And after the F9 trade the bank has 18 LUMBER and 16 ORE

  Scenario: Unlock a 3:1 generic harbor and trade three-for-one
    Given an F9 three-player game on WHITE's rolled turn with 3 BRICK and no harbors
    When WHITE builds roads and a settlement on F9 harbor node 0
    And WHITE executes an F9 trade of "3 BRICK" for "1 WOOL" via GENERIC_THREE_FOR_ONE harbor
    Then after the F9 trade WHITE holds 0 BRICK and 1 WOOL
    And after the F9 trade the bank has 18 BRICK and 18 WOOL

  Scenario: Unlock a 2:1 resource harbor and trade two-for-one
    Given an F9 three-player game on WHITE's rolled turn with 2 LUMBER and no harbors
    When WHITE builds roads and a settlement on F9 harbor node 17
    And WHITE executes an F9 trade of "2 LUMBER" for "1 ORE" via LUMBER_TWO_FOR_ONE harbor
    Then after the F9 trade WHITE holds 0 LUMBER and 1 ORE
    And after the F9 trade the bank has 18 LUMBER and 16 ORE

  Scenario: Blocked or invalid trades leave player and bank unchanged
    Given an F9 three-player game on WHITE's rolled turn with 3 LUMBER and no harbors
    When WHITE attempts an F9 trade of "3 LUMBER" for "1 ORE" via NONE harbor
    Then the F9 trade is rejected without changing resources or bank counts