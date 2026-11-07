package com.fitset.domain.ranking.domain;

public enum RankingBoard {

    WORKOUT_VOLUME("ranking:workout-volume:"),
    WORKOUT_DURATION("ranking:workout-duration:");

    private final String keyPrefix;

    RankingBoard(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }

    public String keyOf(RankingWindow window) {
        return keyPrefix + window.startInclusive() + "~" + window.endExclusive();
    }
}
