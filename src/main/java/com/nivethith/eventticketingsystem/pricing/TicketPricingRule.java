package com.nivethith.eventticketingsystem.pricing;

import com.nivethith.eventticketingsystem.domain.Ticket;

public interface TicketPricingRule {

    double calculatePrice(Ticket ticket);
}
