//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeHinweisService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.shared.Registration;
import org.slf4j.LoggerFactory;

// Zeigt neue Challenges im SideNav-Suffix, ohne das globale UI-Polling zu verändern.
public class ChallengeMenueBadge extends Span {
    private final ChallengeHinweisService service;
    private Registration listener;

    public ChallengeMenueBadge(ChallengeHinweisService service) {
        this.service = service;
        getStyle().set("display", "none").set("min-width", "20px").set("height", "20px")
                .set("padding", "0 5px").set("border-radius", "999px").set("box-sizing", "border-box")
                .set("align-items", "center").set("justify-content", "center")
                .set("background", "var(--readly-primaer, #873b50)").set("color", "white")
                .set("font-weight", "600").set("font-size", "0.75rem");
        getElement().setAttribute("aria-live", "polite");
    }

    // Aktualisiert den Badge beim Anmelden, bei lokalen Leseaktionen und regelmäßig im sichtbaren Browser.
    @Override
    protected void onAttach(AttachEvent event) {
        super.onAttach(event);
        listener = ComponentUtil.addListener(event.getUI(), HinweisGeaendert.class, e -> zeigeAnzahl(e.anzahl));
        aktualisieren();
        getElement().executeJs("""
                const feld = this;
                clearInterval(feld.readlyChallengeTimer);
                let laeuft = false;
                feld.readlyChallengeTimer = setInterval(async () => {
                    if (!feld.isConnected) { clearInterval(feld.readlyChallengeTimer); return; }
                    if (document.hidden || laeuft || !feld.$server) return;
                    laeuft = true;
                    try { await feld.$server.aktualisieren(); }
                    catch (e) { /* Erneuter Versuch beim nächsten Intervall. */ }
                    finally { laeuft = false; }
                }, 60000 + Math.floor(Math.random() * 10000));
                """);
    }

    @Override
    protected void onDetach(DetachEvent event) {
        if (listener != null) { listener.remove(); listener = null; }
        super.onDetach(event);
    }

    // Der Client übermittelt keine Benutzer-ID und kann nur seinen eigenen Zähler abrufen.
    @ClientCallable
    public void aktualisieren() {
        try {
            zeigeAnzahl(service.zaehle());
        } catch (RuntimeException e) {
            setText("");
            getStyle().set("display", "none");
            LoggerFactory.getLogger(ChallengeMenueBadge.class).warn("Challenge-Hinweise konnten nicht geladen werden", e);
        }
    }

    // Übernimmt die serverseitig berechnete Anzahl ohne weitere Datenbankabfrage.
    private void zeigeAnzahl(ChallengeHinweisService.Anzahl anzahl) {
        long gesamt = anzahl.gesamt();
        setText(gesamt == 0 ? "" : Long.toString(gesamt));
        getStyle().set("display", gesamt == 0 ? "none" : "inline-flex");
        getElement().setAttribute("title", anzahl.offiziell() + " neue Challenges, " + anzahl.freunde() + " neue Einladungen");
        getElement().setAttribute("aria-label", gesamt + " ungesehene Challenges");
    }

    // Informiert das Menü unmittelbar nach erfolgreicher Markierung.
    static void meldeAenderung(ChallengeHinweisService.Anzahl anzahl) {
        UI ui = UI.getCurrent();
        if (ui != null) ComponentUtil.fireEvent(ui, new HinweisGeaendert(ui, anzahl));
    }

    public static class HinweisGeaendert extends ComponentEvent<UI> {
        private final ChallengeHinweisService.Anzahl anzahl;
        public HinweisGeaendert(UI ui, ChallengeHinweisService.Anzahl anzahl) {
            super(ui, false);
            this.anzahl = anzahl;
        }
    }
}
