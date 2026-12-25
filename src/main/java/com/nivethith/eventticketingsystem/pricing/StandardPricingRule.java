package com.nivethith.eventticketingsystem.pricing;

import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
        name = "ticket.pricing.variant",
        havingValue = "standard",
        matchIfMissing = true
)
public class StandardPricingRule implements TicketPricingRule {

    @Override
    public double calculatePrice(Ticket ticket) {
        if (ticket == null) {
            throw new InvalidRequestException("Ticket information is required.");
        }
        return ticket.calculatePrice();
    }
}
