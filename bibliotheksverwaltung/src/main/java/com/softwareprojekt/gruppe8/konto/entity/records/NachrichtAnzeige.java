package com.softwareprojekt.gruppe8.konto.entity.records;

import java.time.LocalDateTime;

public record NachrichtAnzeige(
        String inhalt,
        boolean eigeneNachricht,
        LocalDateTime gesendetAm
) {
}