package com.nivethith.eventticketingsystem.pricing;

import com.nivethith.eventticketingsystem.domain.Ticket;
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
        return ticket.calculatePrice();
    }
}
