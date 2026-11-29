package com.softwareprojekt.gruppe8.bibliothek.entity;

public enum Lesestatus {

    MOECHTE_ICH_LESEN("Möchte ich lesen"),
    LESE_ICH_GERADE("Lese ich gerade"),
    GELESEN("Gelesen"),
    ABGEBROCHEN("Abgebrochen");

    private final String anzeigename;

    Lesestatus(String anzeigename) {
        this.anzeigename = anzeigename;
    }

    public String getAnzeigename() {
        return anzeigename;
    }
}