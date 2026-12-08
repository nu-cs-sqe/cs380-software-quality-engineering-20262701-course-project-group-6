package domain;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public enum HarborType {
    NONE(4, EnumSet.allOf(ResourceCardType.class)),
    GENERIC_THREE_FOR_ONE(3, EnumSet.allOf(ResourceCardType.class)),
    LUMBER_TWO_FOR_ONE(2, EnumSet.of(ResourceCardType.LUMBER)),
    BRICK_TWO_FOR_ONE(2, EnumSet.of(ResourceCardType.BRICK)),
    WOOL_TWO_FOR_ONE(2, EnumSet.of(ResourceCardType.WOOL)),
    GRAIN_TWO_FOR_ONE(2, EnumSet.of(ResourceCardType.GRAIN)),
    ORE_TWO_FOR_ONE(2, EnumSet.of(ResourceCardType.ORE));

    private final int tradeRate;
    private final EnumSet<ResourceCardType> acceptedResources;

    HarborType(int tradeRate, EnumSet<ResourceCardType> acceptedResources) {
        this.tradeRate = tradeRate;
        this.acceptedResources = EnumSet.copyOf(acceptedResources);
    }

    public int getTradeRate() {
        return tradeRate;
    }

    public boolean accepts(ResourceCardType resource) {
        return acceptedResources.contains(resource);
    }

    public Set<ResourceCardType> getAcceptedResources() {
        return Collections.unmodifiableSet(acceptedResources);
    }
}
