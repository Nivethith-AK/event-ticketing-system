package com.nivethith.eventticketingsystem.domain;

import java.time.LocalDateTime;

public class ConcessionTicket extends Ticket {

    public ConcessionTicket() {
    }

    public ConcessionTicket(Long id, Event event, Attendee attendee,
                            double basePrice, LocalDateTime purchaseDate) {
        super(id, event, attendee, basePrice, purchaseDate);
    }

    @Override
    public double calculatePrice() {
        return getBasePrice() * 0.75;
    }
}
