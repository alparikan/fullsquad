package com.fullsquad.service;

import com.fullsquad.entity.*;
import com.fullsquad.exception.BadRequestException;
import com.fullsquad.exception.ConflictException;
import com.fullsquad.repository.BookingRepository;
import com.fullsquad.repository.ParticipantRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MatchServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 10, 10, 0);

    @Mock BookingRepository bookingRepository;
    @Mock ParticipantRepository participantRepository;
    @Mock BookingService bookingService;
    @Mock CurrentUserService currentUserService;

    MatchService service;
    User organizer;
    User player;
    Booking match;

    @BeforeEach
    void setUp() throws Exception {
        Clock clock = Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new MatchService(bookingRepository, participantRepository, bookingService,
                currentUserService, new BookingMapper(), clock);

        organizer = user(1L, "Organizer");
        player = user(2L, "Player");

        Facility facility = new Facility("Arena", "Budapest", LocalTime.of(8, 0), LocalTime.of(22, 0));
        Pitch pitch = new Pitch();
        pitch.setFacility(facility);
        pitch.setName("Pitch A");
        pitch.setFormat(PitchFormat.FIVE);
        pitch.setPricePerHour(new BigDecimal("18000"));

        match = new Booking();
        match.setPitch(pitch);
        match.setOrganizer(organizer);
        match.setStartTime(NOW.plusDays(1).withHour(18));
        match.setEndTime(NOW.plusDays(1).withHour(19));
        match.setOpenMatch(true);
        match.setMaxPlayers(3);
        match.setStatus(BookingStatus.CONFIRMED);

        lenient().when(currentUserService.getByEmail("player@fullsquad.hu")).thenReturn(player);
        lenient().when(bookingRepository.findById(5L)).thenReturn(Optional.of(match));
    }

    /** Entities have no setId(), so the id is set with reflection in the test. */
    private static User user(Long id, String name) throws Exception {
        User u = new User(name, name.toLowerCase() + "@fullsquad.hu", "hash", Role.PLAYER);
        Field f = User.class.getDeclaredField("id");
        f.setAccessible(true);
        f.set(u, id);
        return u;
    }

    @Test
    void playerCanJoinOpenMatchAndPricePerPersonIsFixed() {
        var response = service.join("player@fullsquad.hu", 5L);

        verify(participantRepository).save(any(Participant.class));
        assertThat(response.playerCount()).isEqualTo(2);
        // 18 000 HUF / 3 planned players = 6 000 HUF, no matter how many have joined so far
        assertThat(response.pricePerPerson()).isEqualByComparingTo("6000");
    }

    @Test
    void cannotJoinFullMatch() throws Exception {
        match.getParticipants().add(new Participant(match, user(3L, "Other"), NOW));
        match.getParticipants().add(new Participant(match, user(4L, "Another"), NOW));   // 3/3 players

        assertThatThrownBy(() -> service.join("player@fullsquad.hu", 5L))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("full");
    }

    @Test
    void cannotJoinTwice() {
        when(participantRepository.existsByBookingIdAndUserId(5L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> service.join("player@fullsquad.hu", 5L))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void cannotJoinWhenPlayerHasAnotherMatchAtSameTime() {
        when(bookingService.hasTimeClash(2L, match.getStartTime(), match.getEndTime())).thenReturn(true);

        assertThatThrownBy(() -> service.join("player@fullsquad.hu", 5L))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void cannotJoinPrivateBooking() {
        match.setOpenMatch(false);

        assertThatThrownBy(() -> service.join("player@fullsquad.hu", 5L))
                .isInstanceOf(BadRequestException.class);
    }
}
