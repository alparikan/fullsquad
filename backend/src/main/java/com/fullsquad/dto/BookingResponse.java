package com.fullsquad.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** A booking / match as shown to the client. */
public record BookingResponse(
        Long id,
        Long pitchId,
        String pitchName,
        String pitchFormat,
        String facilityName,
        String address,
        LocalDateTime startTime,
        LocalDateTime endTime,
        String organizerName,
        boolean openMatch,
        Integer maxPlayers,
        int playerCount,
        List<String> players,
        BigDecimal totalPrice,
        BigDecimal pricePerPerson,
        String note,
        String status) {
}
