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

public class BuchHochladenCard extends Div {

    private final Span selectedFileLabel = new Span();
    private byte[] buchDateiBytes;
    private String buchDateiName;

    public BuchHochladenCard(Runnable onFileChange) {
        addClassName("readly-upload-card");

        H3 heading = new H3("Buchdatei *");
        heading.addClassName("readly-upload-card-title");

        InMemoryUploadHandler handler = UploadHandler.inMemory((metadata, data) -> {
            this.buchDateiBytes = data;
            this.buchDateiName = metadata.fileName();
            selectedFileLabel.setText("Ausgewählt: " + buchDateiName);
            onFileChange.run();
        });

        Upload upload = new Upload(handler);
        upload.addClassName("readly-upload-dropzone");
        upload.setAcceptedFileTypes("application/epub+zip", "application/pdf", ".epub", ".pdf");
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

    public boolean hasFile() {
        return buchDateiBytes != null && buchDateiBytes.length > 0;
    }

    public byte[] getBuchDateiBytes() { return buchDateiBytes; }
    public String getBuchDateiName() { return buchDateiName; }
}