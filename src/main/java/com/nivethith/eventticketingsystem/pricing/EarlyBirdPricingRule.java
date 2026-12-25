
package com.nivethith.eventticketingsystem.pricing;

import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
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
        if (daysBeforeEvent < 0) {
            throw new IllegalArgumentException(
                    "Early-bird days-before-event must not be negative."
            );
        }

        if (!Double.isFinite(discountPercentage) ||
                discountPercentage < 0 ||
                discountPercentage > 100) {
            throw new IllegalArgumentException(
                    "Early-bird discount percentage must be between 0 and 100."
            );
        }

        this.clock = clock;
        this.daysBeforeEvent = daysBeforeEvent;
        this.discountPercentage = discountPercentage;
    }

    @Override
    public double calculatePrice(Ticket ticket) {

        if (ticket == null) {
            throw new InvalidRequestException(
                    "Ticket information is required."
            );
        }

        double regularPrice = ticket.calculatePrice();

        if (ticket.getEvent() == null ||
                ticket.getEvent().getEventDate() == null) {
            return regularPrice;
        }

        LocalDate purchaseDate = ticket.getPurchaseDate() == null
                ? LocalDate.now(clock)
                : ticket.getPurchaseDate().toLocalDate();

        LocalDate eventDate = ticket.getEvent()
                .getEventDate()
                .toLocalDate();

        long daysUntilEvent = ChronoUnit.DAYS.between(
                purchaseDate,
                eventDate
        );

        if (daysUntilEvent >= daysBeforeEvent) {
            return regularPrice * (1 - discountPercentage / 100);
        }

        return regularPrice;
    }
}
