package com.fullsquad.service;

import com.fullsquad.dto.BookingResponse;
import com.fullsquad.entity.Booking;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Converts Booking entities to DTOs and calculates prices. */
@Component
public class BookingMapper {

    public BookingResponse toResponse(Booking b) {
        List<String> players = new ArrayList<>();
        players.add(b.getOrganizer().getFullName());
        b.getParticipants().forEach(p -> players.add(p.getUser().getFullName()));

        BigDecimal total = totalPrice(b);
        // Open match: the price is split by the planned number of players (maxPlayers), so the
        // price per person is fixed from the start and does not change when someone joins.
        // Private booking: the organizer pays the whole price.
        int splitBy = (b.isOpenMatch() && b.getMaxPlayers() != null) ? b.getMaxPlayers() : 1;
        BigDecimal perPerson = total.divide(BigDecimal.valueOf(splitBy), 2, RoundingMode.HALF_UP);

        return new BookingResponse(
                b.getId(),
                b.getPitch().getId(),
                b.getPitch().getName(),
                b.getPitch().getFormat().name(),
                b.getPitch().getFacility().getName(),
                b.getPitch().getFacility().getAddress(),
                b.getStartTime(),
                b.getEndTime(),
                b.getOrganizer().getFullName(),
                b.isOpenMatch(),
                b.getMaxPlayers(),
                b.getPlayerCount(),
                players,
                total,
                perPerson,
                b.getNote(),
                b.getStatus().name());
    }

    /** price per hour x booked hours. */
    public BigDecimal totalPrice(Booking b) {
        long minutes = Duration.between(b.getStartTime(), b.getEndTime()).toMinutes();
        return b.getPitch().getPricePerHour()
                .multiply(BigDecimal.valueOf(minutes))
                .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }
}
