package com.nivethith.eventticketingsystem.domain;

import java.time.LocalDateTime;

public class VipTicket extends Ticket {

    public VipTicket() {
    }

    public VipTicket(Long id, Event event, Attendee attendee,
                     double basePrice, LocalDateTime purchaseDate) {
        super(id, event, attendee, basePrice, purchaseDate);
    }

    @Override
    public double calculatePrice() {
        return getBasePrice() * 1.5;
    }
}
