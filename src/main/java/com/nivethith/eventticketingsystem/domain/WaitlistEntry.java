package com.nivethith.eventticketingsystem.domain;

import java.time.LocalDateTime;

public class WaitlistEntry {

    private Long id;
    private Event event;
    private Attendee attendee;
    private LocalDateTime requestedAt;

    public WaitlistEntry() {
    }

    public WaitlistEntry(Long id, Event event, Attendee attendee,
                         LocalDateTime requestedAt) {
        this.id = id;
        this.event = event;
        this.attendee = attendee;
        this.requestedAt = requestedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Event getEvent() {
        return event;
    }

    public void setEvent(Event event) {
        this.event = event;
    }

    public Attendee getAttendee() {
        return attendee;
    }

    public void setAttendee(Attendee attendee) {
        this.attendee = attendee;
    }

    public LocalDateTime getRequestedAt() {
        return requestedAt;
    }

    public void setRequestedAt(LocalDateTime requestedAt) {
        this.requestedAt = requestedAt;
    }
}