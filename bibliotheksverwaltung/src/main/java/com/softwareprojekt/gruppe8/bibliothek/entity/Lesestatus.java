package com.softwareprojekt.gruppe8.bibliothek.entity;

// die 4 Status die ein Buch haben kann. Ohne Status ist es einfach null
public enum Lesestatus {

    MOECHTE_ICH_LESEN("Möchte ich lesen"),
    LESE_ICH_GERADE("Lese ich gerade"),
    GELESEN("Gelesen"),
    ABGEBROCHEN("Abgebrochen");

    // Text für die Oberfläche (mit Leerzeichen und Umlauten),
    private final String anzeigename;

    // wird für jeden Wert oben einmal aufgerufen, z.B. MOECHTE_ICH_LESEN bekommt "Möchte ich lesen"
    Lesestatus(String anzeigename) {this.anzeigename = anzeigename;}

    public String getAnzeigename() {return anzeigename;}
}