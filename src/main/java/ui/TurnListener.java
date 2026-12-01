package ui;

interface TurnListener {
    void chooseBuild(BuildMode mode);

    void robberRolled();

    void turnEnded();
}
