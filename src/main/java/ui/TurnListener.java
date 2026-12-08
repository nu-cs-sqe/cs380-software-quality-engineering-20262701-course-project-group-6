package ui;

interface TurnListener {
    void chooseBuild(BuildMode mode);

    void robberRolled();

    void turnEnded();

    void buyDevelopmentCard();

    void viewDevelopmentCards();

    void tradeWithPlayer();

    void openTradeDialog();
}
