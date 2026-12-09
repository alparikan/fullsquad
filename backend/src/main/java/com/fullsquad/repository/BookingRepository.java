package com.fullsquad.repository;

import com.fullsquad.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Double-booking check: is there a confirmed booking for the pitch whose time
     * interval overlaps [start, end)? Two intervals overlap when
     * existing.start < new.end AND existing.end > new.start.
     */
    @Query("""
            SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Booking b
            WHERE b.pitch.id = :pitchId
              AND b.status = com.fullsquad.entity.BookingStatus.CONFIRMED
              AND b.startTime < :end AND b.endTime > :start
            """)
    boolean existsOverlapping(@Param("pitchId") Long pitchId,
                              @Param("start") LocalDateTime start,
                              @Param("end") LocalDateTime end);

    /** Does the user organize a confirmed booking that overlaps [start, end)? */
    @Query("""
            SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Booking b
            WHERE b.organizer.id = :userId
              AND b.status = com.fullsquad.entity.BookingStatus.CONFIRMED
              AND b.startTime < :end AND b.endTime > :start
            """)
    boolean existsOverlappingForOrganizer(@Param("userId") Long userId,
                                          @Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end);

    /** Confirmed bookings of a pitch that overlap [from, to) – used for the daily schedule. */
    @Query("""
            SELECT b FROM Booking b
            WHERE b.pitch.id = :pitchId
              AND b.status = com.fullsquad.entity.BookingStatus.CONFIRMED
              AND b.startTime < :to AND b.endTime > :from
            ORDER BY b.startTime
            """)
    List<Booking> findConfirmedForPitchBetween(@Param("pitchId") Long pitchId,
                                               @Param("from") LocalDateTime from,
                                               @Param("to") LocalDateTime to);

    /** Open matches that start in the future and are not cancelled. */
    @Query("""
            SELECT b FROM Booking b
            WHERE b.openMatch = true
              AND b.status = com.fullsquad.entity.BookingStatus.CONFIRMED
              AND b.startTime > :now
            ORDER BY b.startTime
            """)
    List<Booking> findUpcomingOpenMatches(@Param("now") LocalDateTime now);

    List<Booking> findByOrganizerIdOrderByStartTimeDesc(Long organizerId);

    /** Admin list / CSV export; every filter is optional. */
    @Query("""
            SELECT b FROM Booking b
            WHERE (:pitchId IS NULL OR b.pitch.id = :pitchId)
              AND (:from IS NULL OR b.startTime >= :from)
              AND (:to IS NULL OR b.startTime < :to)
            ORDER BY b.startTime
            """)
    List<Booking> findForAdmin(@Param("pitchId") Long pitchId,
                               @Param("from") LocalDateTime from,
                               @Param("to") LocalDateTime to);
}
