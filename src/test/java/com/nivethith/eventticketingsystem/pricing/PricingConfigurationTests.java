package com.nivethith.eventticketingsystem.pricing;

import com.nivethith.eventticketingsystem.domain.StandardTicket;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PricingConfigurationTests {

    @Test
    void shouldAcceptSupportedPricingVariants() {
        assertDoesNotThrow(() -> new PricingConfiguration("standard"));
        assertDoesNotThrow(() -> new PricingConfiguration("early-bird"));
        assertDoesNotThrow(() -> new PricingConfiguration("standard").applicationClock());
    }

    @Test
    void shouldRejectUnsupportedPricingVariant() {
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new PricingConfiguration("unknown")
        );

        assertTrue(exception.getMessage().contains("Supported values"));
    }

    @Test
    void standardPricingRuleShouldReturnTicketTypePrice() {
        StandardPricingRule rule = new StandardPricingRule();
        StandardTicket ticket = new StandardTicket(null, null, null, 1000, null);

        assertEquals(1000, rule.calculatePrice(ticket), 0.001);
    }

    @Test
    void standardPricingRuleShouldRejectNullTicket() {
        StandardPricingRule rule = new StandardPricingRule();

        assertThrows(InvalidRequestException.class, () -> rule.calculatePrice(null));
    }
}
