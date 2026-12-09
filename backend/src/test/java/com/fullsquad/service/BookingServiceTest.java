package com.fullsquad.service;

import com.fullsquad.dto.BookingRequest;
import com.fullsquad.entity.*;
import com.fullsquad.exception.BadRequestException;
import com.fullsquad.exception.ConflictException;
import com.fullsquad.repository.BookingRepository;
import com.fullsquad.repository.ParticipantRepository;
import com.fullsquad.repository.PitchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    // "now" is fixed to 2026-12-10 10:00 so the tests do not depend on the real date
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 10, 0);

    @Mock BookingRepository bookingRepository;
    @Mock PitchRepository pitchRepository;
    @Mock ParticipantRepository participantRepository;
    @Mock CurrentUserService currentUserService;

    BookingService service;
    User user;
    Pitch pitch;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new BookingService(bookingRepository, pitchRepository, participantRepository,
                currentUserService, new BookingMapper(), clock);

        user = new User("Test Player", "test@fullsquad.hu", "hash", Role.PLAYER);
        Facility facility = new Facility("Arena", "Budapest", LocalTime.of(8, 0), LocalTime.of(22, 0));
        pitch = new Pitch();
        pitch.setFacility(facility);
        pitch.setName("Pitch A");
        pitch.setFormat(PitchFormat.SEVEN);
        pitch.setPricePerHour(new BigDecimal("28000"));

        lenient().when(currentUserService.getByEmail("test@fullsquad.hu")).thenReturn(user);
        lenient().when(pitchRepository.findById(1L)).thenReturn(Optional.of(pitch));
    }

    private BookingRequest request(LocalDateTime start, LocalDateTime end, boolean open, Integer max) {
        return new BookingRequest(1L, start, end, open, max, null);
    }

    @Test
    void createsBookingWhenSlotIsFree() {
        LocalDateTime start = NOW.plusDays(1).withHour(20);
        var response = service.create("test@fullsquad.hu", request(start, start.plusHours(1), true, 14));

        verify(bookingRepository).save(any(Booking.class));
        assertThat(response.openMatch()).isTrue();
        assertThat(response.playerCount()).isEqualTo(1);
        assertThat(response.totalPrice()).isEqualByComparingTo("28000");
    }

    @Test
    void rejectsDoubleBooking() {
        LocalDateTime start = NOW.plusDays(1).withHour(20);
        when(bookingRepository.existsOverlapping(any(), eq(start), eq(start.plusHours(1)))).thenReturn(true);

        assertThatThrownBy(() -> service.create("test@fullsquad.hu", request(start, start.plusHours(1), false, null)))
                .isInstanceOf(ConflictException.class);
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void rejectsBookingOutsideOpeningHours() {
        LocalDateTime start = NOW.plusDays(1).withHour(21).withMinute(30);   // ends 22:30, facility closes 22:00
        assertThatThrownBy(() -> service.create("test@fullsquad.hu", request(start, start.plusHours(1), false, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsTooLongBooking() {
        LocalDateTime start = NOW.plusDays(1).withHour(12);
        assertThatThrownBy(() -> service.create("test@fullsquad.hu", request(start, start.plusHours(3), false, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsBookingNotOnTheFullHour() {
        LocalDateTime start = NOW.plusDays(1).withHour(18).withMinute(30);
        assertThatThrownBy(() -> service.create("test@fullsquad.hu", request(start, start.plusHours(1), false, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsTooManyPlayersForPitchFormat() {
        LocalDateTime start = NOW.plusDays(1).withHour(12);
        assertThatThrownBy(() -> service.create("test@fullsquad.hu", request(start, start.plusHours(1), true, 20)))
                .isInstanceOf(BadRequestException.class);
    }
}
