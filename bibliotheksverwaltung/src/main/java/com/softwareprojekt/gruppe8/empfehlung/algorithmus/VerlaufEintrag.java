package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

/**
 * Eine einzelne bisherige Empfehlung eines Buches mit ihrer Position im Verlauf.
 *
 * @param buchId   ID des empfohlenen Buches
 * @param position Position der Empfehlung im Verlauf; je höher, desto neuer
 * @author Niklas Prell
 */
public record VerlaufEintrag(Long buchId, int position) {
    /**
     * Prüft, ob dieser Eintrag neuer als ein anderer ist.
     *
     * @param andererEintrag Eintrag, mit dem verglichen wird
     * @return {@code true}, wenn dieser Eintrag eine höhere Position hat
     */
    public boolean istNeuerAls(VerlaufEintrag andererEintrag) {
        return position > andererEintrag.position;
    }

    /**
     * Liefert den neueren von zwei Einträgen. Bei gleicher Position wird dieser Eintrag geliefert.
     *
     * @param andererEintrag Eintrag, mit dem verglichen wird
     * @return der Eintrag mit der höheren Position
     */
    public VerlaufEintrag neuererVon(VerlaufEintrag andererEintrag) {
        return andererEintrag.istNeuerAls(this) ? andererEintrag : this;
    }
}