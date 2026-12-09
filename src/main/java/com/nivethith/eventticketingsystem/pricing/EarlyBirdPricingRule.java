package com.nivethith.eventticketingsystem.pricing;

import com.nivethith.eventticketingsystem.domain.Ticket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Component
@ConditionalOnProperty(
        name = "ticket.pricing.variant",
        havingValue = "early-bird"
)
public class EarlyBirdPricingRule implements TicketPricingRule {

    private final Clock clock;
    private final int daysBeforeEvent;
    private final double discountPercentage;

    public EarlyBirdPricingRule(
            Clock clock,
            @Value("${ticket.pricing.early-bird.days-before-event:30}")
            int daysBeforeEvent,
            @Value("${ticket.pricing.early-bird.discount-percentage:10}")
            double discountPercentage
    ) {
        this.clock = clock;
        this.daysBeforeEvent = daysBeforeEvent;
        this.discountPercentage = discountPercentage;
    }

    @Override
    public double calculatePrice(Ticket ticket) {

        double regularPrice = ticket.calculatePrice();

        if (ticket.getEvent() == null ||
                ticket.getEvent().getEventDate() == null) {
            return regularPrice;
        }

        LocalDateTime purchaseDate = ticket.getPurchaseDate();

        if (purchaseDate == null) {
            purchaseDate = LocalDateTime.now(clock);
        }

        long daysUntilEvent = ChronoUnit.DAYS.between(
                purchaseDate,
                ticket.getEvent().getEventDate()
        );

        if (daysUntilEvent >= daysBeforeEvent) {
            return regularPrice * (1 - discountPercentage / 100);
        }

        return regularPrice;
    }
}
