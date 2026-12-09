package com.fullsquad.service;

import com.fullsquad.dto.BookingResponse;
import com.fullsquad.entity.Booking;
import com.fullsquad.entity.BookingStatus;
import com.fullsquad.entity.Participant;
import com.fullsquad.entity.User;
import com.fullsquad.exception.BadRequestException;
import com.fullsquad.exception.ConflictException;
import com.fullsquad.exception.NotFoundException;
import com.fullsquad.repository.BookingRepository;
import com.fullsquad.repository.ParticipantRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

/** Open matches: listing, joining and leaving. */
@Service
public class MatchService {

    private static final Logger log = LoggerFactory.getLogger(MatchService.class);

    private final BookingRepository bookingRepository;
    private final ParticipantRepository participantRepository;
    private final BookingService bookingService;
    private final CurrentUserService currentUserService;
    private final BookingMapper mapper;
    private final Clock clock;

    public MatchService(BookingRepository bookingRepository, ParticipantRepository participantRepository,
                        BookingService bookingService, CurrentUserService currentUserService,
                        BookingMapper mapper, Clock clock) {
        this.bookingRepository = bookingRepository;
        this.participantRepository = participantRepository;
        this.bookingService = bookingService;
        this.currentUserService = currentUserService;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> openMatches() {
        return bookingRepository.findUpcomingOpenMatches(LocalDateTime.now(clock)).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public BookingResponse join(String email, Long bookingId) {
        User user = currentUserService.getByEmail(email);
        Booking match = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Match not found"));

        if (!match.isOpenMatch() || match.getStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("This match is not open for joining");
        }
        if (!match.getStartTime().isAfter(LocalDateTime.now(clock))) {
            throw new BadRequestException("This match has already started");
        }
        if (match.getOrganizer().getId().equals(user.getId())) {
            throw new ConflictException("You are the organizer of this match");
        }
        if (participantRepository.existsByBookingIdAndUserId(bookingId, user.getId())) {
            throw new ConflictException("You have already joined this match");
        }
        if (match.isFull()) {
            throw new ConflictException("This match is already full");
        }
        if (bookingService.hasTimeClash(user.getId(), match.getStartTime(), match.getEndTime())) {
            throw new ConflictException("You already have another match at this time");
        }

        Participant participant = new Participant(match, user, LocalDateTime.now(clock));
        match.getParticipants().add(participant);
        participantRepository.save(participant);

        log.info("User {} joined match {} ({}/{})", email, bookingId, match.getPlayerCount(), match.getMaxPlayers());
        return mapper.toResponse(match);
    }

    @Transactional
    public BookingResponse leave(String email, Long bookingId) {
        User user = currentUserService.getByEmail(email);
        Participant participant = participantRepository.findByBookingIdAndUserId(bookingId, user.getId())
                .orElseThrow(() -> new NotFoundException("You have not joined this match"));
        Booking match = participant.getBooking();
        if (!match.getStartTime().isAfter(LocalDateTime.now(clock))) {
            throw new BadRequestException("You cannot leave a match that has already started");
        }
        match.getParticipants().remove(participant);   // orphanRemoval deletes the row
        log.info("User {} left match {}", email, bookingId);
        return mapper.toResponse(match);
    }

    /** Matches the user has joined (as a participant, not as organizer). */
    @Transactional(readOnly = true)
    public List<BookingResponse> joinedMatches(String email) {
        User user = currentUserService.getByEmail(email);
        return participantRepository.findByUserIdOrderByJoinedAtDesc(user.getId()).stream()
                .map(p -> mapper.toResponse(p.getBooking()))
                .toList();
    }
}
