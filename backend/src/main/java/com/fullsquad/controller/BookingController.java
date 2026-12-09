package com.fullsquad.controller;

import com.fullsquad.dto.BookingRequest;
import com.fullsquad.dto.BookingResponse;
import com.fullsquad.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@AuthenticationPrincipal UserDetails user,
                                  @Valid @RequestBody BookingRequest request) {
        return bookingService.create(user.getUsername(), request);
    }

    /** Bookings organized by the logged-in user. */
    @GetMapping("/me")
    public List<BookingResponse> myBookings(@AuthenticationPrincipal UserDetails user) {
        return bookingService.myBookings(user.getUsername());
    }

    /** Cancels the booking (status = CANCELLED); the row is kept for history. */
    @DeleteMapping("/{id}")
    public BookingResponse cancel(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        return bookingService.cancel(user.getUsername(), id);
    }
}
