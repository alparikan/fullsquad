package com.fullsquad.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Request to book a pitch. If openMatch is true, other players can join until
 * maxPlayers (including the organizer) is reached.
 */
public record BookingRequest(
        @NotNull Long pitchId,
        @NotNull @Future LocalDateTime startTime,
        @NotNull @Future LocalDateTime endTime,
        boolean openMatch,
        @Min(2) @Max(22) Integer maxPlayers,
        @Size(max = 255) String note) {
}
