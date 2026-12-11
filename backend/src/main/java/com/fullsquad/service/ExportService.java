package com.fullsquad.service;

import com.fullsquad.entity.Booking;
import com.fullsquad.repository.BookingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Non-JSON outputs: CSV report for admins and iCalendar (.ics) file for a match. */
@Service
public class ExportService {

    private static final DateTimeFormatter CSV_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter ICS_TIME = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");

    private final BookingRepository bookingRepository;
    private final BookingMapper mapper;

    public ExportService(BookingRepository bookingRepository, BookingMapper mapper) {
        this.bookingRepository = bookingRepository;
        this.mapper = mapper;
    }

    /** text/csv: one line per booking in the given period. */
    @Transactional(readOnly = true)
    public String bookingsCsv(LocalDate from, LocalDate to) {
        List<Booking> bookings = bookingRepository.findStartingBetween(
                from == null ? LocalDateTime.of(2000, 1, 1, 0, 0) : from.atStartOfDay(),
                to == null ? LocalDateTime.of(2100, 1, 1, 0, 0) : to.plusDays(1).atStartOfDay());

        StringBuilder csv = new StringBuilder("id,facility,pitch,organizer,start,end,players,total_price,status\n");
        for (Booking b : bookings) {
            csv.append(b.getId()).append(',')
                    .append(escape(b.getPitch().getFacility().getName())).append(',')
                    .append(escape(b.getPitch().getName())).append(',')
                    .append(escape(b.getOrganizer().getFullName())).append(',')
                    .append(b.getStartTime().format(CSV_TIME)).append(',')
                    .append(b.getEndTime().format(CSV_TIME)).append(',')
                    .append(b.getPlayerCount()).append(',')
                    .append(mapper.totalPrice(b)).append(',')
                    .append(b.getStatus()).append('\n');
        }
        return csv.toString();
    }

    /** Quotes a CSV value if it contains a comma, quote or line break. */
    private String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** text/calendar: a single VEVENT that calendar apps (Google, Outlook, iPhone) can import. */
    @Transactional(readOnly = true)
    public String matchIcs(Long bookingId) {
        Booking b = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new com.fullsquad.exception.NotFoundException("Match not found"));
        String summary = "Football - " + b.getPitch().getFacility().getName() + ", " + b.getPitch().getName();
        return String.join("\r\n",
                "BEGIN:VCALENDAR",
                "VERSION:2.0",
                "PRODID:-//FullSquad//Match//EN",
                "BEGIN:VEVENT",
                "UID:fullsquad-match-" + b.getId() + "@fullsquad",
                "DTSTAMP:" + b.getStartTime().format(ICS_TIME),
                "DTSTART:" + b.getStartTime().format(ICS_TIME),
                "DTEND:" + b.getEndTime().format(ICS_TIME),
                "SUMMARY:" + summary,
                "LOCATION:" + b.getPitch().getFacility().getAddress().replace(",", "\\,"),
                "DESCRIPTION:Organizer: " + b.getOrganizer().getFullName()
                        + "\\nPlayers: " + b.getPlayerCount()
                        + (b.getMaxPlayers() != null ? "/" + b.getMaxPlayers() : ""),
                "END:VEVENT",
                "END:VCALENDAR",
                "");
    }
}
