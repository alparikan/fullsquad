package com.fullsquad.entity;

/** Size of the pitch: 5-a-side, 6-a-side or 7-a-side. */
public enum PitchFormat {
    FIVE(10), SIX(12), SEVEN(14);

    private final int maxPlayers;

    PitchFormat(int maxPlayers) {
        this.maxPlayers = maxPlayers;
    }

    /** Maximum number of players on the pitch (both teams together). */
    public int getMaxPlayers() {
        return maxPlayers;
    }
}
