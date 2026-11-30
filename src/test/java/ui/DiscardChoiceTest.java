package ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import domain.ResourceCardType;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

public class DiscardChoiceTest {

    @Test
    public void ChosenCards_NothingPicked_IsEmpty() {
        DiscardChoice choice = new DiscardChoice(4);

        assertFalse(choice.isComplete());
        assertEquals(Optional.empty(), choice.chosenCards());
    }

    @Test
    public void ChosenCards_ClosedWithTwoOfFourPicked_IsEmpty() {
        DiscardChoice choice = new DiscardChoice(4);
        choice.pick(ResourceCardType.BRICK, 2);

        assertFalse(choice.isComplete());
        assertEquals(Optional.empty(), choice.chosenCards());
    }

    @Test
    public void ChosenCards_TooManyPicked_IsEmpty() {
        DiscardChoice choice = new DiscardChoice(4);
        choice.pick(ResourceCardType.BRICK, 5);

        assertFalse(choice.isComplete());
        assertEquals(Optional.empty(), choice.chosenCards());
    }

    @Test
    public void ChosenCards_ExactlyFourPicked_ReturnsCards() {
        DiscardChoice choice = new DiscardChoice(4);
        choice.pick(ResourceCardType.BRICK, 3);
        choice.pick(ResourceCardType.ORE, 1);
        choice.pick(ResourceCardType.GRAIN, 0);

        assertTrue(choice.isComplete());
        assertEquals(Optional.of(Map.of(ResourceCardType.BRICK, 3, ResourceCardType.ORE, 1)), choice.chosenCards());
    }

    @Test
    public void Pick_SameTypeAgain_ReplacesTheAmount() {
        DiscardChoice choice = new DiscardChoice(4);
        choice.pick(ResourceCardType.BRICK, 2);

        choice.pick(ResourceCardType.BRICK, 4);

        assertEquals(4, choice.getPickedCount());
        assertEquals(Optional.of(Map.of(ResourceCardType.BRICK, 4)), choice.chosenCards());
    }
}
