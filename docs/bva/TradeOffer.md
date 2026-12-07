# TradeOffer BVA — Story 10 (#51)

## Step 1: Public methods and state

`TradeOffer(from, partner, offered, requested)` is an immutable proposal. Its four queries return the two
players and the exact resource maps. Resource cards are the five `ResourceCardType` values; development-card
and fractional quantities cannot be represented by this API. Creating an offer moves no cards.

## Steps 2–3: Types and boundaries

| Input/state | Catalog | Values |
|---|---|---|
| players | Pointer/state | Null; same color; two distinct colors |
| resource maps | Collection | Null; empty (gift); one type; multiple types |
| resource entry | Pointer | Null key; null quantity; valid enum and Integer |
| quantity | Interval [1, Integer.MAX_VALUE] | Integer.MIN_VALUE, -1, 0, 1, Integer.MAX_VALUE |
| types on both sides | Set relationship | Disjoint versus overlapping, for every resource type |
| ownership of maps | Collection | Input mutation; attempted output mutation |

## Step 4: Cases

| ID | Method / state | Expected output | Implemented? |
|---|---|---|---|
| TC1 | `TradeOffer(...) and its queries`: WHITE offers 1 BRICK to BLUE for 1 LUMBER | All four queries return the exact players and positive terms | :white_check_mark: |
| TC2 | `TradeOffer(...) and its queries`: 2 BRICK and 1 WOOL for 1 LUMBER and 1 GRAIN | Multiple types and unequal totals are retained without combining sides | :white_check_mark: |
| TC3 | `TradeOffer(...) and its queries`: Null OfferingPlayer | IllegalArgumentException; no offer is created | :white_check_mark: |
| TC4 | `TradeOffer(...) and its queries`: Null TradingPartner | IllegalArgumentException; no offer is created | :white_check_mark: |
| TC5 | `TradeOffer(...) and its queries`: WHITE offers to WHITE | IllegalArgumentException; players must differ | :white_check_mark: |
| TC6 | `TradeOffer(...) and its queries`: NullOfferedMap | IllegalArgumentException; both sides must give at least one card | :white_check_mark: |
| TC7 | `TradeOffer(...) and its queries`: NullRequestedMap | IllegalArgumentException; both sides must give at least one card | :white_check_mark: |
| TC8 | `TradeOffer(...) and its queries`: EmptyOfferedMap | IllegalArgumentException; both sides must give at least one card | :white_check_mark: |
| TC9 | `TradeOffer(...) and its queries`: EmptyRequestedMap | IllegalArgumentException; both sides must give at least one card | :white_check_mark: |
| TC10 | `TradeOffer(...) and its queries`: NullOfferedType | IllegalArgumentException; resource types and positive quantities are required | :white_check_mark: |
| TC11 | `TradeOffer(...) and its queries`: NullRequestedType | IllegalArgumentException; resource types and positive quantities are required | :white_check_mark: |
| TC12 | `TradeOffer(...) and its queries`: NullOfferedQuantity | IllegalArgumentException; resource types and positive quantities are required | :white_check_mark: |
| TC13 | `TradeOffer(...) and its queries`: NullRequestedQuantity | IllegalArgumentException; resource types and positive quantities are required | :white_check_mark: |
| TC14 | `TradeOffer(...) and its queries`: ZeroOfferedQuantity | IllegalArgumentException; resource types and positive quantities are required | :white_check_mark: |
| TC15 | `TradeOffer(...) and its queries`: ZeroRequestedQuantity | IllegalArgumentException; resource types and positive quantities are required | :white_check_mark: |
| TC16 | `TradeOffer(...) and its queries`: NegativeOfferedQuantity = -1 or Integer.MIN_VALUE | IllegalArgumentException; no arithmetic or card transfer | :white_check_mark: |
| TC17 | `TradeOffer(...) and its queries`: NegativeRequestedQuantity = -1 or Integer.MIN_VALUE | IllegalArgumentException; no arithmetic or card transfer | :white_check_mark: |
| TC18 | `TradeOffer(...) and its queries`: Integer.MAX_VALUE BRICK for Integer.MAX_VALUE LUMBER | Exact positive counts retained; session validates actual holdings | :white_check_mark: |
| TC19 | `TradeOffer(...) and its queries`: Each of the five resource types appears on both sides | IllegalArgumentException; overlapping types are prohibited | :white_check_mark: |
| TC20 | `TradeOffer(...) and its queries`: Caller edits supplied maps and attempts to edit query results | Defensive immutable copies preserve the original accepted terms | :white_check_mark: |
