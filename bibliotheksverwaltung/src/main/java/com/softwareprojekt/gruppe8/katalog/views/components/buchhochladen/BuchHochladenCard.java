package com.softwareprojekt.gruppe8.katalog.views.components.buchhochladen;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.server.streams.InMemoryUploadHandler;
import com.vaadin.flow.server.streams.UploadHandler;

/**
 * UI-Komponente (Card) zum Hochladen der Buchdatei (EPUB oder PDF, max. 50 MB).
 * Speichert die hochgeladenen Bytes und den Dateinamen im Arbeitsspeicher und
 * benachrichtigt die aufrufende View bei erfolgreicher Auswahl über einen Callback.
 * 
 * @author Marco Mijatovic
 */
public class BuchHochladenCard extends Div {

    private final Span selectedFileLabel = new Span();
    private byte[] buchDateiBytes;
    private String buchDateiName;

    /**
     * Erstellt die Upload-Card inklusive Drag-and-Drop-Zone, Dateityp-Beschränkung und Größenlimit.
     *
     * @param onFileChange Callback, der ausgeführt wird, sobald eine Datei hochgeladen wurde
     */
    public BuchHochladenCard(Runnable onFileChange) {
        addClassName("readly-upload-card");

        H3 heading = new H3("Buchdatei *");
        heading.addClassName("readly-upload-card-title");

        // Datei direkt im Speicher entgegennehmen, Dateinamen anzeigen und View benachrichtigen
        InMemoryUploadHandler handler = UploadHandler.inMemory((metadata, data) -> {
            this.buchDateiBytes = data;
            this.buchDateiName = metadata.fileName();
            selectedFileLabel.setText("Ausgewählt: " + buchDateiName);
            onFileChange.run();
        });

        Upload upload = new Upload(handler);
        upload.addClassName("readly-upload-dropzone");
        // Getrennte Angaben für MIME-Types und Dateiendungen (inkl. serverseitiger Validierung ab Vaadin 25.2, setAcceptedFileTypes() ist veraltet)
        upload.setAcceptedMimeTypes("application/epub+zip", "application/pdf");
        upload.setAcceptedFileExtensions(".epub", ".pdf");
        upload.setMaxFiles(1);
        upload.setMaxFileSize(50 * 1024 * 1024); // 50 MB
        upload.setUploadButton(new Button("Datei auswählen"));
        upload.setDropLabel(new Span("Datei hierher ziehen oder"));

        upload.addFileRejectedListener(e -> Notification.show("Datei abgelehnt: " + e.getErrorMessage()));

        selectedFileLabel.addClassName("file-selected-badge");

        Paragraph hint = new Paragraph("EPUB oder PDF · maximal 50 MB");
        hint.addClassName("upload-meta-hint");

        add(heading, upload, selectedFileLabel, hint);
    }

    /**
     * Prüft, ob eine nicht-leere Buchdatei hochgeladen wurde.
     *
     * @return {@code true}, wenn Dateibytes vorhanden sind
     */
    public boolean hasFile() {
        return buchDateiBytes != null && buchDateiBytes.length > 0;
    }

    /** @return die hochgeladenen Rohdaten der Buchdatei oder {@code null}, falls noch keine hochgeladen wurde */
    public byte[] getBuchDateiBytes() { return buchDateiBytes; }

    /** @return der ursprüngliche Dateiname der hochgeladenen Buchdatei */
    public String getBuchDateiName() { return buchDateiName; }
}