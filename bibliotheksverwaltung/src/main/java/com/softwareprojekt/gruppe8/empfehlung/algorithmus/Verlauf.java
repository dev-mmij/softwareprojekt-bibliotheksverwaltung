package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import com.softwareprojekt.gruppe8.empfehlung.domain.Feedback;

import java.util.*;

public class Verlauf {
    private final Map<Long, VerlaufEintrag> verlaufEintraege;

    public Verlauf(List<VerlaufEintrag> verlauf) {
        verlaufEintraege = new HashMap<>();
        for (VerlaufEintrag eintrag : verlauf) {
            verlaufEintraege.merge(eintrag.buchId(), eintrag, VerlaufEintrag::neuererVon);
        }
    }

    public Feedback aktuellesFeedback(Long buchId) {
        VerlaufEintrag eintrag = verlaufEintraege.get(buchId);
        if (eintrag == null) {
            return Feedback.NICHT_BEWERTET;
        }
        return eintrag.feedback();
    }

    public boolean hatFeedback(Long buchId, Feedback feedback) {
        return wurdeEmpfohlen(buchId) && aktuellesFeedback(buchId) == feedback;
    }

    public boolean wurdeKuerzlichEmpfohlen(Long buchId, int naechstePosition, int mindestAbstand) {
        VerlaufEintrag eintrag = verlaufEintraege.get(buchId);
        return eintrag != null && naechstePosition - eintrag.position() < mindestAbstand;
    }

    public boolean wurdeEmpfohlen(Long buchId) {
        return verlaufEintraege.containsKey(buchId);
    }

    public int letztePosition(Long buchId) {
        VerlaufEintrag eintrag = verlaufEintraege.get(buchId);
        if (eintrag == null) {
            throw new IllegalArgumentException("Buch " + buchId + " wurde noch nie empfohlen.");
        }
        return eintrag.position();
    }
}
