package com.softwareprojekt.gruppe8.konto.entity.records;

import java.time.LocalDateTime;

public record FreundAnzeige(
        Long userId,
        String anzeigename,
        byte[] profilbild,
        LocalDateTime befreundetSeit,
        long ungeleseneNachrichten,
        boolean stummgeschaltet
) {
}