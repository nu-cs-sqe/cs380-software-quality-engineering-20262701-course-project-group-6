package domain;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/** An immutable proposal; each instance represents a separate offer, even if its terms are identical. */
public class TradeOffer {
    private final PlayerColor offeringPlayer;
    private final PlayerColor tradingPartner;
    private final Map<ResourceCardType, Integer> offeredResources;
    private final Map<ResourceCardType, Integer> requestedResources;

    /**
     * Copies positive, disjoint resource terms for two distinct players without transferring cards.
     * @throws IllegalArgumentException if either player, map, resource, or positive quantity is invalid
     */
    public TradeOffer(PlayerColor offeringPlayer, PlayerColor tradingPartner,
            Map<ResourceCardType, Integer> offeredResources, Map<ResourceCardType, Integer> requestedResources) {
        requirePlayer(offeringPlayer);
        requirePlayer(tradingPartner);
        if (offeringPlayer == tradingPartner) {
            throw new IllegalArgumentException("Player " + offeringPlayer + " cannot trade with themselves");
        }
        this.offeringPlayer = offeringPlayer;
        this.tradingPartner = tradingPartner;
        this.offeredResources = copyResources(offeredResources);
        this.requestedResources = copyResources(requestedResources);
        if (!Collections.disjoint(this.offeredResources.keySet(), this.requestedResources.keySet())) {
            throw new IllegalArgumentException("A resource type cannot be offered and requested in the same trade");
        }
    }

    public PlayerColor getOfferingPlayer() {
        return offeringPlayer;
    }

    public PlayerColor getTradingPartner() {
        return tradingPartner;
    }

    public Map<ResourceCardType, Integer> getOfferedResources() {
        return Map.copyOf(offeredResources);
    }

    public Map<ResourceCardType, Integer> getRequestedResources() {
        return Map.copyOf(requestedResources);
    }

    private static void requirePlayer(PlayerColor player) {
        if (player == null) {
            throw new IllegalArgumentException("Trading player is required");
        }
    }

    private static Map<ResourceCardType, Integer> copyResources(Map<ResourceCardType, Integer> resources) {
        if (resources == null || resources.isEmpty()) {
            throw new IllegalArgumentException("Each trading player must offer at least one resource card");
        }
        Map<ResourceCardType, Integer> copy = new EnumMap<>(ResourceCardType.class);
        resources.forEach((type, amount) -> {
            ResourceArguments.requireType(type);
            if (amount == null) {
                throw new IllegalArgumentException("A quantity is required for " + type);
            }
            ResourceArguments.requirePositiveAmount(amount);
            copy.put(type, amount);
        });
        return Map.copyOf(copy);
    }
}
