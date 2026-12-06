package domain;

import java.util.Map;

public class TradeOffer {
    private final PlayerColor offeringPlayer;
    private final PlayerColor tradingPartner;
    private final Map<ResourceCardType, Integer> offeredResources;
    private final Map<ResourceCardType, Integer> requestedResources;

    public TradeOffer(PlayerColor offeringPlayer, PlayerColor tradingPartner,
            Map<ResourceCardType, Integer> offeredResources, Map<ResourceCardType, Integer> requestedResources) {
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
}
