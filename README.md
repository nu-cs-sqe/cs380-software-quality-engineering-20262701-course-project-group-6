![Gradle Build](https://github.com/nu-cs-sqe/cs380-software-quality-engineering-20262701-course-project-group-6/actions/workflows/main.yml/badge.svg)
# Settlers of Catan

## Contributors
- Omar Coleman
- Ryan Rosu
- Daniel Shoshin

## Dependencies
- JDK 11
- JUnit 5.10
- Gradle 8.10

## Exceptions
### Code Coverage
- The `ui` package (View classes and `Main`) is excluded from coverage and mutation testing.
- PIT shows 1152 of 1154 lines covered. The 2 missed lines are the private constructor in `ResourceArguments`,
  which only exists so the class can't be created. JaCoCo ignores it and reports 100% branch coverage.

### Mutation Testing
- No equivalent mutants. All mutants are killed.

### Others
- 3 or 4 players only, on the fixed beginner board (no random board).
- Instead of the oldest player going first, players roll dice and the highest roller picks a color first. The pick
  order is the turn order.
- Two setup modes: beginner (the rulebook's starting pieces) and manual placement.
- In `docs/bva/GameSession.md`, test IDs jump from TC194 to TC300 because Stories 9 and 10 were built at the same
  time.
