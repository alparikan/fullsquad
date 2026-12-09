package com.fullsquad.config;

import com.fullsquad.entity.Booking;
import com.fullsquad.entity.BookingStatus;
import com.fullsquad.entity.Participant;
import com.fullsquad.repository.BookingRepository;
import com.fullsquad.repository.PitchRepository;
import com.fullsquad.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Creates a few demo bookings relative to today (Flyway seed data cannot contain
 * "tomorrow"), so the application has upcoming open matches right after start.
 */
@Component
public class DemoDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final BookingRepository bookingRepository;
    private final PitchRepository pitchRepository;
    private final UserRepository userRepository;

    public DemoDataLoader(BookingRepository bookingRepository, PitchRepository pitchRepository,
                          UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.pitchRepository = pitchRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (bookingRepository.count() > 0 || pitchRepository.count() < 3) {
            return;
        }
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        var alp = userRepository.findByEmail("alp@fullsquad.hu").orElseThrow();
        var bence = userRepository.findByEmail("bence@fullsquad.hu").orElseThrow();
        var dora = userRepository.findByEmail("dora@fullsquad.hu").orElseThrow();

        Booking open1 = booking(2L, bence.getId(), tomorrow.atTime(LocalTime.of(20, 0)), 14, "7-a-side, all levels welcome");
        open1.getParticipants().add(new Participant(open1, dora, LocalDateTime.now()));
        bookingRepository.save(open1);

        bookingRepository.save(booking(1L, dora.getId(), tomorrow.plusDays(1).atTime(LocalTime.of(18, 0)), 10, "Need 4-5 more players"));

        Booking privateBooking = booking(3L, alp.getId(), tomorrow.plusDays(2).atTime(LocalTime.of(19, 0)), null, null);
        bookingRepository.save(privateBooking);

        log.info("Demo bookings created");
    }

    private Booking booking(Long pitchId, Long organizerId, LocalDateTime start, Integer maxPlayers, String note) {
        Booking b = new Booking();
        b.setPitch(pitchRepository.getReferenceById(pitchId));
        b.setOrganizer(userRepository.getReferenceById(organizerId));
        b.setStartTime(start);
        b.setEndTime(start.plusHours(1));
        b.setOpenMatch(maxPlayers != null);
        b.setMaxPlayers(maxPlayers);
        b.setNote(note);
        b.setStatus(BookingStatus.CONFIRMED);
        return b;
    }
}
