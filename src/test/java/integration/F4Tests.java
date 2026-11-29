package integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import domain.GameSession;
import domain.PlayerColor;
import domain.ResourceCardType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.Arrays;
import java.util.Map;
import java.util.Random;

public class F4Tests {
    private GameSession game;
    private IllegalStateException robberError;

    @Given("^a 3-player robber game with turn order (.+) and dice that roll ([1-6](?:, [1-6])*)$")
    public void aThreePlayerRobberGame(String colors, String dice) {
        int[] faces = Arrays.stream(dice.split(", ")).mapToInt(Integer::parseInt).toArray();
        game = new GameSession(3, new Random(), SeededDice.rolling(faces));
        game.rollForStartingOrder();
        for (PlayerColor color : ColorList.parse(colors)) {
            game.pickColor(color);
        }
    }

    @When("the players roll and pass the dice {int} times")
    public void thePlayersRollAndPass(int turns) {
        for (int turn = 0; turn < turns; turn++) {
            game.rollDice();
            game.endTurn();
        }
    }

    @When("{word} rolls a {int}")
    public void rollsA(String color, int total) {
        assertEquals(PlayerColor.valueOf(color), game.getCurrentColor());
        assertEquals(total, game.rollDice().getTotal());
    }

    @When("{word} discards {int} {word}")
    public void discards(String color, int amount, String type) {
        game.discard(PlayerColor.valueOf(color), Map.of(ResourceCardType.valueOf(type), amount));
    }

    @When("{word} moves the robber to hex {int}")
    public void movesTheRobber(String color, int tileId) {
        assertEquals(PlayerColor.valueOf(color), game.getCurrentColor());
        game.moveRobber(tileId);
    }

    @When("{word} steals from {word}")
    public void stealsFrom(String color, String victim) {
        assertEquals(PlayerColor.valueOf(color), game.getCurrentColor());
        game.steal(PlayerColor.valueOf(victim));
    }

    @When("{word} passes the dice")
    public void passesTheDice(String color) {
        assertEquals(PlayerColor.valueOf(color), game.getCurrentColor());
        game.endTurn();
    }

    @When("{word} tries to pass the dice")
    public void triesToPassTheDice(String color) {
        assertEquals(PlayerColor.valueOf(color), game.getCurrentColor());
        try {
            game.endTurn();
        } catch (IllegalStateException error) {
            robberError = error;
        }
    }

    @When("{word} tries to move the robber to hex {int}")
    public void triesToMoveTheRobber(String color, int tileId) {
        assertEquals(PlayerColor.valueOf(color), game.getCurrentColor());
        try {
            game.moveRobber(tileId);
        } catch (IllegalStateException error) {
            robberError = error;
        }
    }

    @Then("{word} must discard {int} cards")
    public void mustDiscard(String color, int amount) {
        assertEquals(amount, game.getDiscardsOwed().get(PlayerColor.valueOf(color)));
    }

    @Then("{word} has {int} cards in hand")
    public void hasCardsInHand(String color, int cards) {
        int total = 0;
        for (ResourceCardType type : ResourceCardType.values()) {
            total += game.getResourceCount(PlayerColor.valueOf(color), type);
        }
        assertEquals(cards, total);
    }

    @Then("{word} holds {int} {word}")
    public void holds(String color, int amount, String type) {
        assertEquals(amount, game.getResourceCount(PlayerColor.valueOf(color), ResourceCardType.valueOf(type)));
    }

    @Then("the bank holds {int} {word}")
    public void theBankHolds(int amount, String type) {
        assertEquals(amount, game.getBankResourceCount(ResourceCardType.valueOf(type)));
    }

    @Then("the robber is on hex {int}")
    public void theRobberIsOnHex(int tileId) {
        assertEquals(tileId, game.getBoard().getRobberTileId());
    }

    @Then("the robber action is rejected with the message {string}")
    public void theRobberActionIsRejected(String message) {
        assertNotNull(robberError);
        assertEquals(message, robberError.getMessage());
    }
}
