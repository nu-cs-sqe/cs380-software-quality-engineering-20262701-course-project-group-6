package ui;

import domain.ResourceCardType;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

final class DiscardChoice {
    private final int owed;
    private final Map<ResourceCardType, Integer> picked = new EnumMap<>(ResourceCardType.class);

    DiscardChoice(int owed) {
        this.owed = owed;
    }

    void pick(ResourceCardType type, int amount) {
        picked.put(type, amount);
    }

    int getPickedCount() {
        return picked.values().stream().mapToInt(Integer::intValue).sum();
    }

    boolean isComplete() {
        return getPickedCount() == owed;
    }

    Optional<Map<ResourceCardType, Integer>> chosenCards() {
        if (!isComplete()) {
            return Optional.empty();
        }
        Map<ResourceCardType, Integer> cards = new EnumMap<>(ResourceCardType.class);
        picked.forEach((type, amount) -> {
            if (amount > 0) {
                cards.put(type, amount);
            }
        });
        return Optional.of(cards);
    }
}
