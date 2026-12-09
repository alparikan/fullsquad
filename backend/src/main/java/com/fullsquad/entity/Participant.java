package com.fullsquad.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * A player who joined an open match. This is a separate entity (and not a plain
 * {@code @ManyToMany}) because the join table stores extra data: joinedAt.
 */
@Entity
@Table(name = "participants",
        uniqueConstraints = @UniqueConstraint(columnNames = {"booking_id", "user_id"}))
public class Participant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "joined_at", nullable = false)
    private LocalDateTime joinedAt;

    public Participant() {
    }

    public Participant(Booking booking, User user, LocalDateTime joinedAt) {
        this.booking = booking;
        this.user = user;
        this.joinedAt = joinedAt;
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public User getUser() { return user; }
    public LocalDateTime getJoinedAt() { return joinedAt; }
}
