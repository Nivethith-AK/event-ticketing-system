package com.nivethith.eventticketingsystem.pricing;

import com.nivethith.eventticketingsystem.domain.ConcessionTicket;
import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.StandardTicket;
import com.nivethith.eventticketingsystem.domain.VipTicket;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EarlyBirdPricingRuleTests {

    private static final LocalDateTime PURCHASE_DATE =
            LocalDateTime.of(2026, 12, 11, 10, 0);
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-11T10:00:00Z"),
            ZoneOffset.UTC
    );

    @Test
    void shouldApplyDiscountAtEarlyBirdBoundary() {
        EarlyBirdPricingRule rule = new EarlyBirdPricingRule(CLOCK, 30, 10);
        StandardTicket ticket = ticketForDaysAfterPurchase(30);

        assertEquals(900, rule.calculatePrice(ticket), 0.001);
    }

    @Test
    void shouldNotApplyDiscountInsideEarlyBirdWindow() {
        EarlyBirdPricingRule rule = new EarlyBirdPricingRule(CLOCK, 30, 10);
        StandardTicket ticket = ticketForDaysAfterPurchase(29);

        assertEquals(1000, rule.calculatePrice(ticket), 0.001);
    }

    @Test
    void shouldUseInjectedClockWhenPurchaseDateIsMissing() {
        EarlyBirdPricingRule rule = new EarlyBirdPricingRule(CLOCK, 30, 10);
        StandardTicket ticket = ticketForDaysAfterPurchase(30);
        ticket.setPurchaseDate(null);

        assertEquals(900, rule.calculatePrice(ticket), 0.001);
    }

    @Test
    void shouldReturnRegularPriceWhenEventDateIsUnavailable() {
        EarlyBirdPricingRule rule = new EarlyBirdPricingRule(CLOCK, 30, 10);
        StandardTicket ticket = new StandardTicket(null, null, null, 1000, null);

        assertEquals(1000, rule.calculatePrice(ticket), 0.001);
    }

    @Test
    void shouldRejectInvalidConfiguration() {
        assertThrows(IllegalArgumentException.class,
                () -> new EarlyBirdPricingRule(CLOCK, -1, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new EarlyBirdPricingRule(CLOCK, 30, -0.1));
        assertThrows(IllegalArgumentException.class,
                () -> new EarlyBirdPricingRule(CLOCK, 30, 100.1));
        assertThrows(IllegalArgumentException.class,
                () -> new EarlyBirdPricingRule(CLOCK, 30, Double.NaN));
    }

    @Test
    void shouldRejectNullTicket() {
        EarlyBirdPricingRule rule = new EarlyBirdPricingRule(CLOCK, 30, 10);

        assertThrows(InvalidRequestException.class, () -> rule.calculatePrice(null));
    }

    @Test
    void shouldApplyEarlyBirdDiscountToVipAndConcessionTickets() {
        EarlyBirdPricingRule rule = new EarlyBirdPricingRule(CLOCK, 30, 10);
        Event earlyBirdEvent = new Event(1L, "Test event", "Pricing test",
                PURCHASE_DATE.plusDays(35), null);
        VipTicket vipTicket = new VipTicket(
                1L, earlyBirdEvent, null, 1000, PURCHASE_DATE);
        ConcessionTicket concessionTicket = new ConcessionTicket(
                2L, earlyBirdEvent, null, 1000, PURCHASE_DATE);

        assertEquals(1350, rule.calculatePrice(vipTicket), 0.001);
        assertEquals(675, rule.calculatePrice(concessionTicket), 0.001);
    }

    @Test
    void shouldApplyRegularSubtypeMultipliersOutsideEarlyBirdWindow() {
        EarlyBirdPricingRule rule = new EarlyBirdPricingRule(CLOCK, 30, 10);
        Event lateEvent = new Event(1L, "Test event", "Pricing test",
                PURCHASE_DATE.plusDays(10), null);
        VipTicket vipTicket = new VipTicket(
                1L, lateEvent, null, 1000, PURCHASE_DATE);
        ConcessionTicket concessionTicket = new ConcessionTicket(
                2L, lateEvent, null, 1000, PURCHASE_DATE);

        assertEquals(1500, rule.calculatePrice(vipTicket), 0.001);
        assertEquals(750, rule.calculatePrice(concessionTicket), 0.001);
    }

    private StandardTicket ticketForDaysAfterPurchase(long days) {
        LocalDateTime eventDate = PURCHASE_DATE.plusDays(days);
        Event event = new Event(1L, "Test event", "Pricing test",
                eventDate, null);
        return new StandardTicket(
                1L, event, null, 1000, PURCHASE_DATE);
    }
}
