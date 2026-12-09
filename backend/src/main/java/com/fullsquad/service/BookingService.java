package com.fullsquad.service;

import com.fullsquad.dto.BookingRequest;
import com.fullsquad.dto.BookingResponse;
import com.fullsquad.entity.*;
import com.fullsquad.exception.BadRequestException;
import com.fullsquad.exception.ConflictException;
import com.fullsquad.exception.ForbiddenException;
import com.fullsquad.exception.NotFoundException;
import com.fullsquad.repository.BookingRepository;
import com.fullsquad.repository.ParticipantRepository;
import com.fullsquad.repository.PitchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    static final long MIN_MINUTES = 60;
    static final long MAX_MINUTES = 120;

    private final BookingRepository bookingRepository;
    private final PitchRepository pitchRepository;
    private final ParticipantRepository participantRepository;
    private final CurrentUserService currentUserService;
    private final BookingMapper mapper;
    private final Clock clock;

    public BookingService(BookingRepository bookingRepository, PitchRepository pitchRepository,
                          ParticipantRepository participantRepository, CurrentUserService currentUserService,
                          BookingMapper mapper, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.pitchRepository = pitchRepository;
        this.participantRepository = participantRepository;
        this.currentUserService = currentUserService;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public BookingResponse create(String email, BookingRequest req) {
        User organizer = currentUserService.getByEmail(email);
        Pitch pitch = pitchRepository.findById(req.pitchId())
                .orElseThrow(() -> new NotFoundException("Pitch not found"));

        validate(pitch, req);

        // Business rule 1: no double booking of the same pitch
        if (bookingRepository.existsOverlapping(pitch.getId(), req.startTime(), req.endTime())) {
            throw new ConflictException("This pitch is already booked in the selected time slot");
        }
        // Business rule 2: a player cannot be in two matches at the same time
        if (hasTimeClash(organizer.getId(), req.startTime(), req.endTime())) {
            throw new ConflictException("You already have another match at this time");
        }

        Booking booking = new Booking();
        booking.setPitch(pitch);
        booking.setOrganizer(organizer);
        booking.setStartTime(req.startTime());
        booking.setEndTime(req.endTime());
        booking.setOpenMatch(req.openMatch());
        booking.setMaxPlayers(req.openMatch() ? req.maxPlayers() : null);
        booking.setNote(req.note());
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);

        log.info("Booking {} created by {} for pitch {}", booking.getId(), email, pitch.getId());
        return mapper.toResponse(booking);
    }

    private void validate(Pitch pitch, BookingRequest req) {
        LocalDateTime start = req.startTime();
        LocalDateTime end = req.endTime();
        Facility facility = pitch.getFacility();

        if (!pitch.isActive()) {
            throw new BadRequestException("This pitch is not available for booking");
        }
        if (!start.isAfter(LocalDateTime.now(clock))) {
            throw new BadRequestException("The booking must start in the future");
        }
        if (!end.isAfter(start)) {
            throw new BadRequestException("End time must be after start time");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < MIN_MINUTES || minutes > MAX_MINUTES) {
            throw new BadRequestException("A booking must last between 1 and 2 hours");
        }
        // Pitches are rented by the hour (like real football pitches): 18:00-19:00, 19:00-21:00 ...
        if (start.getMinute() != 0 || start.getSecond() != 0 || minutes % 60 != 0) {
            throw new BadRequestException("Bookings start on the full hour and last 1 or 2 full hours");
        }
        if (!start.toLocalDate().equals(end.toLocalDate())
                || start.toLocalTime().isBefore(facility.getOpensAt())
                || end.toLocalTime().isAfter(facility.getClosesAt())) {
            throw new BadRequestException("The facility is open from " + facility.getOpensAt()
                    + " to " + facility.getClosesAt());
        }
        if (req.openMatch()) {
            int limit = pitch.getFormat().getMaxPlayers();
            if (req.maxPlayers() == null || req.maxPlayers() < 2 || req.maxPlayers() > limit) {
                throw new BadRequestException("For an open match, max players must be between 2 and " + limit);
            }
        }
    }

    /** true if the user organizes or has joined a confirmed match overlapping [start, end). */
    boolean hasTimeClash(Long userId, LocalDateTime start, LocalDateTime end) {
        return bookingRepository.existsOverlappingForOrganizer(userId, start, end)
                || participantRepository.existsOverlappingForUser(userId, start, end);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> myBookings(String email) {
        User user = currentUserService.getByEmail(email);
        return bookingRepository.findByOrganizerIdOrderByStartTimeDesc(user.getId()).stream()
                .map(mapper::toResponse)
                .toList();
    }

    /** The organizer can cancel an upcoming booking; an admin can cancel any booking. */
    @Transactional
    public BookingResponse cancel(String email, Long bookingId) {
        User user = currentUserService.getByEmail(email);
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking not found"));

        boolean isAdmin = user.getRole() == Role.ADMIN;
        if (!isAdmin && !booking.getOrganizer().getId().equals(user.getId())) {
            throw new ForbiddenException("Only the organizer can cancel this booking");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("Booking is already cancelled");
        }
        if (!isAdmin && !booking.getStartTime().isAfter(LocalDateTime.now(clock))) {
            throw new BadRequestException("A booking that has already started cannot be cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        log.info("Booking {} cancelled by {}", bookingId, email);
        return mapper.toResponse(booking);
    }
}
