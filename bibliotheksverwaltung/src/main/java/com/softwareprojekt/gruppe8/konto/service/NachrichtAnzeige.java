package com.softwareprojekt.gruppe8.konto.service;

import java.time.LocalDateTime;

public record NachrichtAnzeige(
        String inhalt,
        boolean eigeneNachricht,
        LocalDateTime gesendetAm
) {
}