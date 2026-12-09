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
        @NotNull(message = "Please choose a pitch") Long pitchId,
        @NotNull(message = "Start time is required")
        @Future(message = "Start time must be in the future") LocalDateTime startTime,
        @NotNull(message = "End time is required")
        @Future(message = "End time must be in the future") LocalDateTime endTime,
        boolean openMatch,
        @Min(value = 2, message = "Max. players must be at least 2")
        @Max(value = 22, message = "Max. players can be at most 22") Integer maxPlayers,
        @Size(max = 255, message = "The note can be at most 255 characters") String note) {
}
