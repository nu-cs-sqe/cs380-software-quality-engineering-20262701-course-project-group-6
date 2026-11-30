package domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Random;
import org.easymock.EasyMock;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

public class PlayerTest {
    @Test
    public void GetPublicVictoryPointCount_HiddenCardsAndCity_OnlyBuildingsArePublic() {
        Player player = new Player(PlayerColor.WHITE);
        assertEquals(2, player.getPublicVictoryPointCount());
        player.collectDevCard(DevCardType.VICTORY_POINT);
        player.collectDevCard(DevCardType.VICTORY_POINT);
        player.placeCityPiece();
        assertEquals(3, player.getPublicVictoryPointCount());
        assertEquals(5, player.getVictoryPointCount());
    }

    @Test
    public void GetPlayableDevCardCount_NewThenMatureCards_OnlyOldCopiesArePlayable() {
        Player player = new Player(PlayerColor.WHITE);
        assertEquals(0, player.getPlayableDevCardCount(DevCardType.KNIGHT));
        player.collectDevCard(DevCardType.KNIGHT);
        assertEquals(0, player.getPlayableDevCardCount(DevCardType.KNIGHT));
        player.endTurn();
        player.collectDevCard(DevCardType.KNIGHT);
        assertEquals(1, player.getPlayableDevCardCount(DevCardType.KNIGHT));
        player.endTurn();
        assertEquals(2, player.getPlayableDevCardCount(DevCardType.KNIGHT));
        player.useDevCard(DevCardType.KNIGHT);
        assertEquals(0, player.getPlayableDevCardCount(DevCardType.KNIGHT));
        player.endTurn();
        assertEquals(1, player.getPlayableDevCardCount(DevCardType.KNIGHT));
    }

    @Test
    public void GetPlayableDevCardCount_VictoryPoint_NeverPlayable() {
        Player player = new Player(PlayerColor.WHITE);
        player.collectDevCard(DevCardType.VICTORY_POINT);
        player.endTurn();

        assertEquals(0, player.getPlayableDevCardCount(DevCardType.VICTORY_POINT));
        assertEquals(1, player.getDevCardCount(DevCardType.VICTORY_POINT));
    }

    @Test
    public void GetPlayableDevCardCount_NullType_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.WHITE);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> player.getPlayableDevCardCount(null));

        assertEquals("Development card type is required", error.getMessage());
    }

    @Test
    public void Constructor_BlueColor_StartsWithBeginnerPieces() {
        Player player = new Player(PlayerColor.BLUE);

        assertEquals(PlayerColor.BLUE, player.getColor());
        assertEquals(3, player.getSettlementsRemaining());
        assertEquals(4, player.getCitiesRemaining());
        assertEquals(13, player.getRoadsRemaining());
    }

    @Test
    public void Constructor_NullColor_ThrowsIllegalArgumentException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> new Player(null));

        assertEquals("Player color is required", exception.getMessage());
    }

    @Test
    public void PlaceSettlementPiece_ThreeRemaining_TwoRemaining() {
        Player player = new Player(PlayerColor.BLUE);

        player.placeSettlementPiece();

        assertEquals(2, player.getSettlementsRemaining());
    }

    @Test
    public void PlaceSettlementPiece_OneRemaining_NoneRemaining() {
        Player player = new Player(PlayerColor.BLUE);
        player.placeSettlementPiece();
        player.placeSettlementPiece();
        player.placeSettlementPiece();

        assertEquals(0, player.getSettlementsRemaining());
    }

    @Test
    public void PlaceSettlementPiece_NoneRemaining_ThrowsIllegalStateException() {
        Player player = new Player(PlayerColor.BLUE);
        player.placeSettlementPiece();
        player.placeSettlementPiece();
        player.placeSettlementPiece();

        IllegalStateException exception = assertThrows(IllegalStateException.class, player::placeSettlementPiece);

        assertEquals("Player BLUE has no settlements left to place (max 5)", exception.getMessage());
        assertEquals(0, player.getSettlementsRemaining());
    }

    @Test
    public void PlaceSettlementPiece_NoneRemainingThenOneUpgraded_NoneRemainingAgain() {
        Player player = new Player(PlayerColor.BLUE);
        player.placeSettlementPiece();
        player.placeSettlementPiece();
        player.placeSettlementPiece();
        player.placeCityPiece();

        player.placeSettlementPiece();

        assertEquals(0, player.getSettlementsRemaining());
    }

    @Test
    public void PlaceCityPiece_NewPlayer_OneCityUsedOneSettlementReturned() {
        Player player = new Player(PlayerColor.BLUE);

        player.placeCityPiece();

        assertEquals(3, player.getCitiesRemaining());
        assertEquals(4, player.getSettlementsRemaining());
    }

    @Test
    public void PlaceCityPiece_OneCityRemaining_NoCitiesRemaining() {
        Player player = new Player(PlayerColor.BLUE);
        player.placeSettlementPiece();
        player.placeSettlementPiece();
        player.placeCityPiece();
        player.placeCityPiece();
        player.placeCityPiece();

        player.placeCityPiece();

        assertEquals(0, player.getCitiesRemaining());
    }

    @Test
    public void PlaceCityPiece_NoCitiesRemaining_ThrowsIllegalStateException() {
        Player player = new Player(PlayerColor.BLUE);
        player.placeSettlementPiece();
        player.placeSettlementPiece();
        player.placeSettlementPiece();
        player.placeCityPiece();
        player.placeCityPiece();
        player.placeCityPiece();
        player.placeCityPiece();

        IllegalStateException exception = assertThrows(IllegalStateException.class, player::placeCityPiece);

        assertEquals("Player BLUE has no cities left to place (max 4)", exception.getMessage());
        assertEquals(0, player.getCitiesRemaining());
        assertEquals(4, player.getSettlementsRemaining());
    }

    @Test
    public void PlaceCityPiece_NoSettlementsPlaced_ThrowsIllegalStateException() {
        Player player = new Player(PlayerColor.BLUE);
        player.placeCityPiece();
        player.placeCityPiece();

        IllegalStateException exception = assertThrows(IllegalStateException.class, player::placeCityPiece);

        assertEquals("Player BLUE has no settlement to upgrade to a city", exception.getMessage());
        assertEquals(2, player.getCitiesRemaining());
        assertEquals(5, player.getSettlementsRemaining());
    }

    @Test
    public void PlaceRoadPiece_ThirteenRemaining_TwelveRemaining() {
        Player player = new Player(PlayerColor.BLUE);

        player.placeRoadPiece();

        assertEquals(12, player.getRoadsRemaining());
    }

    @Test
    public void PlaceRoadPiece_OneRemaining_NoneRemaining() {
        Player player = new Player(PlayerColor.BLUE);
        for (int roadsPlaced = 2; roadsPlaced < 14; roadsPlaced++) {
            player.placeRoadPiece();
        }

        player.placeRoadPiece();

        assertEquals(0, player.getRoadsRemaining());
    }

    @Test
    public void PlaceRoadPiece_NoneRemaining_ThrowsIllegalStateException() {
        Player player = new Player(PlayerColor.BLUE);
        for (int roadsPlaced = 2; roadsPlaced < 15; roadsPlaced++) {
            player.placeRoadPiece();
        }

        IllegalStateException exception = assertThrows(IllegalStateException.class, player::placeRoadPiece);

        assertEquals("Player BLUE has no roads left to place (max 15)", exception.getMessage());
        assertEquals(0, player.getRoadsRemaining());
    }

    @Test
    public void GetVictoryPointCount_NewPlayer_ReturnsTwo() {
        Player player = new Player(PlayerColor.BLUE);

        int victoryPoints = player.getVictoryPointCount();

        assertEquals(2, victoryPoints);
    }

    @Test
    public void GetVictoryPointCount_OneSettlementOneCity_ReturnsThree() {
        Player player = new Player(PlayerColor.BLUE);
        player.placeCityPiece();

        int victoryPoints = player.getVictoryPointCount();

        assertEquals(3, victoryPoints);
    }

    @Test
    public void GetVictoryPointCount_NoSettlementsFourCities_ReturnsEight() {
        Player player = new Player(PlayerColor.BLUE);
        player.placeSettlementPiece();
        player.placeSettlementPiece();
        player.placeCityPiece();
        player.placeCityPiece();
        player.placeCityPiece();
        player.placeCityPiece();

        int victoryPoints = player.getVictoryPointCount();

        assertEquals(8, victoryPoints);
    }

    @Test
    public void CollectResource_NewPlayerOneBrick_OneBrickInHand() {
        Player player = new Player(PlayerColor.BLUE);

        player.collectResource(ResourceCardType.BRICK, 1);

        assertEquals(1, player.getResourceCount(ResourceCardType.BRICK));
        assertEquals(1, player.getTotalResourceCount());
    }

    @Test
    public void CollectResource_OneBrickCollectTwo_ThreeBricks() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectResource(ResourceCardType.BRICK, 1);

        player.collectResource(ResourceCardType.BRICK, 2);

        assertEquals(3, player.getResourceCount(ResourceCardType.BRICK));
    }

    @Test
    public void CollectResource_ZeroAmount_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.BLUE);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> player.collectResource(ResourceCardType.BRICK, 0));

        assertEquals("Resource amount must be at least 1 (was 0)", exception.getMessage());
        assertEquals(0, player.getResourceCount(ResourceCardType.BRICK));
    }

    @Test
    public void CollectResource_OneBrickCollectOneOre_BrickUnchanged() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectResource(ResourceCardType.BRICK, 1);

        player.collectResource(ResourceCardType.ORE, 1);

        assertEquals(1, player.getResourceCount(ResourceCardType.BRICK));
        assertEquals(1, player.getResourceCount(ResourceCardType.ORE));
    }

    @Test
    public void CollectResource_NullType_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.BLUE);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> player.collectResource(null, 1));

        assertEquals("Resource type is required", exception.getMessage());
    }

    @Test
    public void UseResource_ThreeBricksUseOne_TwoBricks() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectResource(ResourceCardType.BRICK, 3);

        player.useResource(ResourceCardType.BRICK, 1);

        assertEquals(2, player.getResourceCount(ResourceCardType.BRICK));
    }

    @Test
    public void UseResource_TwoBricksUseTwo_NoBricks() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectResource(ResourceCardType.BRICK, 2);

        player.useResource(ResourceCardType.BRICK, 2);

        assertEquals(0, player.getResourceCount(ResourceCardType.BRICK));
    }

    @Test
    public void UseResource_TwoBricksUseThree_ThrowsIllegalStateException() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectResource(ResourceCardType.BRICK, 2);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> player.useResource(ResourceCardType.BRICK, 3));

        assertEquals("Player BLUE has 2 BRICK but tried to use 3", exception.getMessage());
        assertEquals(2, player.getResourceCount(ResourceCardType.BRICK));
    }

    @Test
    public void UseResource_ZeroAmount_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectResource(ResourceCardType.BRICK, 2);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> player.useResource(ResourceCardType.BRICK, 0));

        assertEquals("Resource amount must be at least 1 (was 0)", exception.getMessage());
        assertEquals(2, player.getResourceCount(ResourceCardType.BRICK));
    }

    @Test
    public void UseResource_NullType_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.BLUE);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> player.useResource(null, 1));

        assertEquals("Resource type is required", exception.getMessage());
    }

    @ParameterizedTest
    @EnumSource(ResourceCardType.class)
    public void GetResourceCount_NewPlayer_ReturnsZero(ResourceCardType type) {
        Player player = new Player(PlayerColor.BLUE);

        int count = player.getResourceCount(type);

        assertEquals(0, count);
    }

    @Test
    public void GetResourceCount_TwoBricksAskForOre_ReturnsZero() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectResource(ResourceCardType.BRICK, 2);

        int count = player.getResourceCount(ResourceCardType.ORE);

        assertEquals(0, count);
    }

    @Test
    public void GetResourceCount_NullType_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.BLUE);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> player.getResourceCount(null));

        assertEquals("Resource type is required", exception.getMessage());
    }

    @Test
    public void GetTotalResourceCount_NewPlayer_ReturnsZero() {
        Player player = new Player(PlayerColor.BLUE);

        int total = player.getTotalResourceCount();

        assertEquals(0, total);
    }

    @Test
    public void GetTotalResourceCount_TwoBricksOneOfEachOther_ReturnsSix() {
        Player player = new Player(PlayerColor.BLUE);
        for (ResourceCardType type : ResourceCardType.values()) {
            player.collectResource(type, 1);
        }
        player.collectResource(ResourceCardType.BRICK, 1);

        int total = player.getTotalResourceCount();

        assertEquals(6, total);
    }

    @Test
    public void CollectDevCard_NewPlayerOneKnight_OneKnight() {
        Player player = new Player(PlayerColor.BLUE);

        player.collectDevCard(DevCardType.KNIGHT);

        assertEquals(1, player.getDevCardCount(DevCardType.KNIGHT));
    }

    @Test
    public void CollectDevCard_OneKnightCollectAnother_TwoKnights() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.KNIGHT);

        player.collectDevCard(DevCardType.KNIGHT);

        assertEquals(2, player.getDevCardCount(DevCardType.KNIGHT));
    }

    @Test
    public void CollectDevCard_NewPlayerOneKnight_MonopolyUnchanged() {
        Player player = new Player(PlayerColor.BLUE);

        player.collectDevCard(DevCardType.KNIGHT);

        assertEquals(0, player.getDevCardCount(DevCardType.MONOPOLY));
    }

    @Test
    public void CollectDevCard_NullType_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.BLUE);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> player.collectDevCard(null));

        assertEquals("Development card type is required", exception.getMessage());
    }

    @ParameterizedTest
    @EnumSource(DevCardType.class)
    public void GetDevCardCount_NewPlayer_ReturnsZero(DevCardType type) {
        Player player = new Player(PlayerColor.BLUE);

        int count = player.getDevCardCount(type);

        assertEquals(0, count);
    }

    @Test
    public void GetDevCardCount_NullType_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.BLUE);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> player.getDevCardCount(null));

        assertEquals("Development card type is required", exception.getMessage());
    }

    @Test
    public void UseDevCard_KnightFromEarlierTurn_NoKnightsAndOneKnightPlayed() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.KNIGHT);
        player.endTurn();

        player.useDevCard(DevCardType.KNIGHT);

        assertEquals(0, player.getDevCardCount(DevCardType.KNIGHT));
        assertEquals(1, player.getKnightsPlayed());
    }

    @Test
    public void UseDevCard_TwoKnightsFromEarlierTurn_OneKnightLeft() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.KNIGHT);
        player.collectDevCard(DevCardType.KNIGHT);
        player.endTurn();

        player.useDevCard(DevCardType.KNIGHT);

        assertEquals(1, player.getDevCardCount(DevCardType.KNIGHT));
    }

    @Test
    public void UseDevCard_KnightBoughtThisTurn_ThrowsIllegalStateException() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.KNIGHT);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> player.useDevCard(DevCardType.KNIGHT));

        assertEquals("Player BLUE cannot play a KNIGHT on the turn it was bought", exception.getMessage());
        assertEquals(1, player.getDevCardCount(DevCardType.KNIGHT));
    }

    @Test
    public void UseDevCard_NoMonopoly_ThrowsIllegalStateException() {
        Player player = new Player(PlayerColor.BLUE);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> player.useDevCard(DevCardType.MONOPOLY));

        assertEquals("Player BLUE has no MONOPOLY to play", exception.getMessage());
        assertEquals(0, player.getDevCardCount(DevCardType.MONOPOLY));
    }

    @Test
    public void UseDevCard_SecondCardSameTurn_ThrowsIllegalStateException() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.KNIGHT);
        player.collectDevCard(DevCardType.KNIGHT);
        player.endTurn();
        player.useDevCard(DevCardType.KNIGHT);

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> player.useDevCard(DevCardType.KNIGHT));

        assertEquals("Player BLUE has already played a development card this turn", exception.getMessage());
        assertEquals(1, player.getDevCardCount(DevCardType.KNIGHT));
        assertEquals(1, player.getKnightsPlayed());
    }

    @Test
    public void UseDevCard_VictoryPoint_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.VICTORY_POINT);
        player.endTurn();

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> player.useDevCard(DevCardType.VICTORY_POINT));

        assertEquals("Victory Point cards are never played; they count while held", exception.getMessage());
        assertEquals(1, player.getDevCardCount(DevCardType.VICTORY_POINT));
    }

    @Test
    public void UseDevCard_NullType_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.BLUE);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> player.useDevCard(null));

        assertEquals("Development card type is required", exception.getMessage());
    }

    @Test
    public void UseDevCard_MonopolyFromEarlierTurn_NoKnightPlayed() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.MONOPOLY);
        player.endTurn();

        player.useDevCard(DevCardType.MONOPOLY);

        assertEquals(0, player.getDevCardCount(DevCardType.MONOPOLY));
        assertEquals(0, player.getKnightsPlayed());
    }

    @Test
    public void UseDevCard_OneOldOneNewKnight_PlaysOldKnight() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.KNIGHT);
        player.endTurn();
        player.collectDevCard(DevCardType.KNIGHT);

        player.useDevCard(DevCardType.KNIGHT);

        assertEquals(1, player.getDevCardCount(DevCardType.KNIGHT));
    }

    @Test
    public void EndTurn_AfterPlayingCard_CanPlayAnotherNextTurn() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.KNIGHT);
        player.collectDevCard(DevCardType.KNIGHT);
        player.endTurn();
        player.useDevCard(DevCardType.KNIGHT);

        player.endTurn();
        player.useDevCard(DevCardType.KNIGHT);

        assertEquals(0, player.getDevCardCount(DevCardType.KNIGHT));
        assertEquals(2, player.getKnightsPlayed());
    }

    @Test
    public void GetKnightsPlayed_NewPlayer_ReturnsZero() {
        Player player = new Player(PlayerColor.BLUE);

        int knightsPlayed = player.getKnightsPlayed();

        assertEquals(0, knightsPlayed);
    }

    @Test
    public void GetVictoryPointCount_VictoryPointBoughtThisTurn_ReturnsThree() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.VICTORY_POINT);

        int victoryPoints = player.getVictoryPointCount();

        assertEquals(3, victoryPoints);
    }

    @Test
    public void GetVictoryPointCount_TwoVictoryPointCards_ReturnsFour() {
        Player player = new Player(PlayerColor.BLUE);
        player.collectDevCard(DevCardType.VICTORY_POINT);
        player.endTurn();
        player.collectDevCard(DevCardType.VICTORY_POINT);

        int victoryPoints = player.getVictoryPointCount();

        assertEquals(4, victoryPoints);
    }

    @Test
    public void LoseRandomResource_NoCards_ThrowsIllegalStateException() {
        Player player = new Player(PlayerColor.RED);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> player.loseRandomResource(new Random()));

        assertEquals("Player RED has no resource cards to lose", error.getMessage());
    }

    @Test
    public void LoseRandomResource_OneOre_ReturnsOreAndLeavesNone() {
        Player player = new Player(PlayerColor.RED);
        player.collectResource(ResourceCardType.ORE, 1);
        Random random = EasyMock.createStrictMock(Random.class);
        EasyMock.expect(random.nextInt(1)).andReturn(0);
        EasyMock.replay(random);

        ResourceCardType lost = player.loseRandomResource(random);

        assertEquals(ResourceCardType.ORE, lost);
        assertEquals(0, player.getResourceCount(ResourceCardType.ORE));
        EasyMock.verify(random);
    }

    @Test
    public void LoseRandomResource_FirstCardPicked_ReturnsLumber() {
        Player player = new Player(PlayerColor.RED);
        player.collectResource(ResourceCardType.LUMBER, 1);
        player.collectResource(ResourceCardType.ORE, 2);
        Random random = EasyMock.createStrictMock(Random.class);
        EasyMock.expect(random.nextInt(3)).andReturn(0);
        EasyMock.replay(random);

        ResourceCardType lost = player.loseRandomResource(random);

        assertEquals(ResourceCardType.LUMBER, lost);
        assertEquals(0, player.getResourceCount(ResourceCardType.LUMBER));
        assertEquals(2, player.getResourceCount(ResourceCardType.ORE));
        EasyMock.verify(random);
    }

    @Test
    public void LoseRandomResource_LastCardPicked_ReturnsOre() {
        Player player = new Player(PlayerColor.RED);
        player.collectResource(ResourceCardType.LUMBER, 1);
        player.collectResource(ResourceCardType.ORE, 2);
        Random random = EasyMock.createStrictMock(Random.class);
        EasyMock.expect(random.nextInt(3)).andReturn(2);
        EasyMock.replay(random);

        ResourceCardType lost = player.loseRandomResource(random);

        assertEquals(ResourceCardType.ORE, lost);
        assertEquals(1, player.getResourceCount(ResourceCardType.LUMBER));
        assertEquals(1, player.getResourceCount(ResourceCardType.ORE));
        EasyMock.verify(random);
    }

    @Test
    public void LoseRandomResource_NullRandom_ThrowsIllegalArgumentException() {
        Player player = new Player(PlayerColor.RED);
        player.collectResource(ResourceCardType.ORE, 1);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> player.loseRandomResource(null));

        assertEquals("Random is required to pick a card", error.getMessage());
        assertEquals(1, player.getResourceCount(ResourceCardType.ORE));
    }
}
