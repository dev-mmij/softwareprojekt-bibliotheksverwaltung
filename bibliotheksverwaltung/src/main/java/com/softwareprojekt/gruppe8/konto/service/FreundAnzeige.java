package com.softwareprojekt.gruppe8.konto.service;

import java.time.LocalDateTime;

public record FreundAnzeige(
        Long userId,
        String username,
        String anzeigename,
        byte[] profilbild,
        LocalDateTime befreundetSeit,
        long ungeleseneNachrichten,
        boolean stummgeschaltet
) {
}