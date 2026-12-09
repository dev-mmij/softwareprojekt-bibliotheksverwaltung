//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.domain;

public enum FreundeChallengeTyp {
    BUCH("Ein bestimmtes Buch lesen"), SEITEN("Eine bestimmte Seitenzahl lesen"), BUECHER("Mehrere Bücher lesen");
    private final String label;
    FreundeChallengeTyp(String label) { this.label = label; }
    public String getLabel() { return label; }
}
