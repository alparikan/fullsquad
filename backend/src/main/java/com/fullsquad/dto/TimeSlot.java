package com.fullsquad.dto;

import java.time.LocalDateTime;

/** A time interval in which a pitch is already booked. */
public record TimeSlot(LocalDateTime startTime, LocalDateTime endTime) {
}
