package domain;

import java.util.Map;

public class TradeOffer {
    private final PlayerColor offeringPlayer;
    private final PlayerColor tradingPartner;
    private final Map<ResourceCardType, Integer> offeredResources;
    private final Map<ResourceCardType, Integer> requestedResources;

    public TradeOffer(PlayerColor offeringPlayer, PlayerColor tradingPartner,
            Map<ResourceCardType, Integer> offeredResources, Map<ResourceCardType, Integer> requestedResources) {
        requirePlayer(offeringPlayer);
        requirePlayer(tradingPartner);
        if (offeringPlayer == tradingPartner) {
            throw new IllegalArgumentException("Player " + offeringPlayer + " cannot trade with themselves");
        }
        this.offeringPlayer = offeringPlayer;
        this.tradingPartner = tradingPartner;
        this.offeredResources = Map.copyOf(offeredResources);
        this.requestedResources = Map.copyOf(requestedResources);
    }

    public PlayerColor getOfferingPlayer() {
        return offeringPlayer;
    }

    public PlayerColor getTradingPartner() {
        return tradingPartner;
    }

    public Map<ResourceCardType, Integer> getOfferedResources() {
        return offeredResources;
    }

    public Map<ResourceCardType, Integer> getRequestedResources() {
        return requestedResources;
    }

    private static void requirePlayer(PlayerColor player) {
        if (player == null) {
            throw new IllegalArgumentException("Trading player is required");
        }
    }
}
