package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Verlauf der bisherigen Empfehlungen eines Benutzers.
 * <p>
 * Pro Buch wird nur der neueste Eintrag berücksichtigt, sprich der mit der höchsten Position.
 *
 * @author Niklas Prell
 */
public class Verlauf {
    private final Map<Long, VerlaufEintrag> verlaufEintraege;

    /**
     * Erzeugt den Verlauf aus den übergebenen Einträgen, wobei pro Buch der Eintrag mit der
     * höchsten Position gespeichert wird.
     *
     * @param verlaufEintraege bisherige Empfehlungen des Benutzers
     */
    public Verlauf(List<VerlaufEintrag> verlaufEintraege) {
        this.verlaufEintraege = new HashMap<>();
        for (VerlaufEintrag eintrag : verlaufEintraege) {
            this.verlaufEintraege.merge(eintrag.buchId(), eintrag, VerlaufEintrag::neuererVon);
        }
    }

    /**
     * Liefert das Feedback des neuesten Eintrags zu einem Buch.
     * Wurde das Buch noch nie empfohlen, wird {@code Feedback.NICHT_BEWERTET} geliefert.
     *
     * @param buchId ID des Buches
     * @return aktuelles Feedback des Buches
     */
    public Feedback aktuellesFeedback(Long buchId) {
        VerlaufEintrag eintrag = verlaufEintraege.get(buchId);
        if (eintrag == null) {
            return Feedback.NICHT_BEWERTET;
        }
        return eintrag.feedback();
    }

    /**
     * Prüft, ob ein Buch empfohlen wurde und aktuell das angegebene Feedback hat.
     * Anders als bei {@link #aktuellesFeedback(Long)} ist das Ergebnis für nie empfohlene Bücher immer
     * {@code false}, auch bei {@code Feedback.NICHT_BEWERTET}.
     *
     * @param buchId   ID des Buches
     * @param feedback zu prüfendes Feedback
     * @return {@code true}, wenn das Buch empfohlen wurde und aktuell dieses Feedback hat
     */
    public boolean hatFeedback(Long buchId, Feedback feedback) {
        return wurdeEmpfohlen(buchId) && aktuellesFeedback(buchId) == feedback;
    }

    /**
     * Prüft, ob ein Buch kürzlich empfohlen wurde.
     * Als kürzlich gilt ein Buch, wenn der Abstand zwischen der nächsten Position und der Position seines
     * neuesten Eintrags kleiner als der Mindestabstand ist:
     * <p>
     * naechstePosition − letzte Position &lt; mindestabstand
     *
     * @param buchId           ID des Buches
     * @param naechstePosition Position der ersten Empfehlung der neuen Runde
     * @param mindestabstand   Mindestabstand in Karten, aus dem Parameter MINDESTABSTAND_WIEDERHOLUNG
     * @return {@code true}, wenn das Buch kürzlich empfohlen wurde; {@code false} auch für nie empfohlene Bücher
     */
    public boolean wurdeKuerzlichEmpfohlen(Long buchId, int naechstePosition, int mindestabstand) {
        VerlaufEintrag eintrag = verlaufEintraege.get(buchId);
        return eintrag != null && naechstePosition - eintrag.position() < mindestabstand;
    }

    /**
     * Prüft, ob es zu einem Buch mindestens einen Eintrag im Verlauf gibt.
     *
     * @param buchId ID des Buches
     * @return {@code true}, wenn das Buch schon einmal empfohlen wurde
     */
    public boolean wurdeEmpfohlen(Long buchId) {
        return verlaufEintraege.containsKey(buchId);
    }

    /**
     * Liefert die Position des neuesten Eintrags zu einem Buch.
     * Darf nur für Bücher aufgerufen werden, die bereits empfohlen wurden.
     *
     * @param buchId ID des Buches
     * @return Position der letzten Empfehlung des Buches
     * @throws IllegalArgumentException wenn das Buch noch nie empfohlen wurde
     */
    public int letztePosition(Long buchId) {
        VerlaufEintrag eintrag = verlaufEintraege.get(buchId);
        if (eintrag == null) {
            throw new IllegalArgumentException("Buch " + buchId + " wurde noch nie empfohlen.");
        }
        return eintrag.position();
    }
}
