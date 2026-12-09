package com.fullsquad.controller;

import com.fullsquad.dto.BookingResponse;
import com.fullsquad.service.ExportService;
import com.fullsquad.service.MatchService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchService matchService;
    private final ExportService exportService;

    public MatchController(MatchService matchService, ExportService exportService) {
        this.matchService = matchService;
        this.exportService = exportService;
    }

    @GetMapping("/open")
    public List<BookingResponse> openMatches() {
        return matchService.openMatches();
    }

    @GetMapping("/joined")
    public List<BookingResponse> joined(@AuthenticationPrincipal UserDetails user) {
        return matchService.joinedMatches(user.getUsername());
    }

    @PostMapping("/{bookingId}/join")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse join(@AuthenticationPrincipal UserDetails user, @PathVariable Long bookingId) {
        return matchService.join(user.getUsername(), bookingId);
    }

    @DeleteMapping("/{bookingId}/leave")
    public BookingResponse leave(@AuthenticationPrincipal UserDetails user, @PathVariable Long bookingId) {
        return matchService.leave(user.getUsername(), bookingId);
    }

    /** Non-JSON endpoint: iCalendar file (text/calendar) that can be imported into any calendar app. */
    @GetMapping(value = "/{bookingId}/calendar.ics", produces = "text/calendar")
    public ResponseEntity<String> calendar(@PathVariable Long bookingId) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "calendar", java.nio.charset.StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("match-" + bookingId + ".ics").build().toString())
                .body(exportService.matchIcs(bookingId));
    }
}
