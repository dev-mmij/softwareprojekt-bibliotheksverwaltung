package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.algorithmus.Begruendung;
import org.springframework.stereotype.Component;

/**
 * Formuliert Begründungen anhand fester Textvorlagen. Für jede Begründungsart gibt es einen Satz,
 * in den bei Bedarf der Name des Genres oder Autors eingesetzt wird.
 *
 * @author Niklas Prell
 */
@Component
public class RegelbasierterFormulierer implements BegruendungsFormulierer {
    /**
     * {@inheritDoc}
     */
    @Override
    public String formuliere(Begruendung begruendung) {
        return switch (begruendung.art()) {
            case ENTDECKUNG ->
                    "Dieses Buch ist eine Entdeckung für dich: Werke dieses Autors und aus diesem Genre kennst du noch nicht";
            case BEREITS_GEMOCHT -> "Dieses Buch hat dir schon gefallen.";
            case GEFOLGTER_AUTOR -> "Dieses Buch könnte dir gefallen, da du " + begruendung.bezug() + " folgst.";
            case GEMOCHTER_AUTOR -> "Dir hat schon ein Buch von " + begruendung.bezug() + " gefallen.";
            case LIEBLINGSGENRE ->
                    "Dieses Buch könnte dir gefallen. Es stammt aus deinem Lieblingsgenre " + begruendung.bezug() + ".";
            case GEMOCHTES_GENRE -> "Andere Bücher des Genres " + begruendung.bezug() + " haben dir bereits gefallen.";
            case ALLGEMEIN ->
                    "Dieses Buch könnte dir eventuell gefallen. Bewerte es, um noch passendere Empfehlungen zu erhalten!";
        };
    }
}
