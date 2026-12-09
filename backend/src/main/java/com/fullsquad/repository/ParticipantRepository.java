package com.fullsquad.repository;

import com.fullsquad.entity.Participant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {

    boolean existsByBookingIdAndUserId(Long bookingId, Long userId);

    Optional<Participant> findByBookingIdAndUserId(Long bookingId, Long userId);

    List<Participant> findByUserIdOrderByJoinedAtDesc(Long userId);

    /** Has the user joined another confirmed match that overlaps [start, end)? */
    @Query("""
            SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Participant p
            WHERE p.user.id = :userId
              AND p.booking.status = com.fullsquad.entity.BookingStatus.CONFIRMED
              AND p.booking.startTime < :end AND p.booking.endTime > :start
            """)
    boolean existsOverlappingForUser(@Param("userId") Long userId,
                                     @Param("start") LocalDateTime start,
                                     @Param("end") LocalDateTime end);
}
