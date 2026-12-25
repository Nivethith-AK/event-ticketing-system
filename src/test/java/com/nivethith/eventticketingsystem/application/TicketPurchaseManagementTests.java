package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.ConcessionTicket;
import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.StandardTicket;
import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.domain.VipTicket;
import com.nivethith.eventticketingsystem.domain.WaitlistEntry;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.pricing.EarlyBirdPricingRule;
import com.nivethith.eventticketingsystem.pricing.TicketPricingRule;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryAttendeeStore;
import com.nivethith.eventticketingsystem.storage.InMemoryEventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryTicketStore;
import com.nivethith.eventticketingsystem.storage.InMemoryWaitlistStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.WaitlistStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketPurchaseManagementTests {

    private TicketStore ticketStore;
    private EventStore eventStore;
    private AttendeeStore attendeeStore;
    private TicketPricingRule ticketPricingRule;
    private WaitlistStore waitlistStore;
    private TicketPurchaseManagement management;

    private Event event;
    private Attendee attendee;
    private Venue venue;
    private Ticket ticket;

    private final Long EVENT_ID = 1L;
    private final Long ATTENDEE_ID = 1L;

    private final LocalDateTime FIXED_NOW =
            LocalDateTime.of(2026, 12, 11, 10, 0);

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-12-11T10:00:00Z"),
            ZoneOffset.UTC
    );

    @BeforeEach
    void setUp() {
        ticketStore = mock(TicketStore.class);
        eventStore = mock(EventStore.class);
        attendeeStore = mock(AttendeeStore.class);
        ticketPricingRule = mock(TicketPricingRule.class);
        waitlistStore = mock(WaitlistStore.class);

        management = new TicketPurchaseManagement(
                ticketStore,
                eventStore,
                attendeeStore,
                ticketPricingRule,
                clock,
                waitlistStore
        );

        event = mock(Event.class);
        attendee = mock(Attendee.class);
        venue = mock(Venue.class);
        ticket = mock(Ticket.class);

        when(eventStore.findById(EVENT_ID))
                .thenReturn(Optional.of(event));

        when(attendeeStore.findById(ATTENDEE_ID))
                .thenReturn(Optional.of(attendee));

        when(event.getEventDate())
                .thenReturn(FIXED_NOW.plusDays(30));

        when(event.getVenue()).thenReturn(venue);
        when(venue.getCapacity()).thenReturn(100);
        when(ticket.getBasePrice()).thenReturn(5000.0);

        when(ticketStore.findByEventId(EVENT_ID))
                .thenReturn(List.of());
    }

    @Test
    void shouldPurchaseTicketSuccessfully() {
        when(ticketStore.save(ticket)).thenReturn(ticket);

        Ticket result = management.purchaseTicket(
                EVENT_ID,
                ATTENDEE_ID,
                ticket
        );

        assertSame(ticket, result);

        verify(ticket).setId(null);
        verify(ticket).setEvent(event);
        verify(ticket).setAttendee(attendee);
        verify(ticket).setPurchaseDate(FIXED_NOW);
        verify(ticketStore).save(ticket);
    }

    @Test
    void shouldRejectPurchaseWhenTicketIsNull() {
        assertThrows(
                InvalidRequestException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        null
                )
        );

        verifyNoInteractions(eventStore, attendeeStore, ticketStore);
    }

    @Test
    void shouldRejectPurchaseForPastEvent() {
        when(event.getEventDate())
                .thenReturn(FIXED_NOW.minusDays(1));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        ticket
                )
        );

        verify(ticketStore, never()).save(any());
    }

    @Test
    void shouldRejectPurchaseWhenVenueCapacityIsReached() {
        when(venue.getCapacity()).thenReturn(1);

        when(ticketStore.findByEventId(EVENT_ID))
                .thenReturn(List.of(mock(Ticket.class)));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        ticket
                )
        );

        verify(ticketStore, never()).save(any());
    }

    @Test
    void shouldRejectNonPositiveAndNonFiniteBasePrices() {
        double[] invalidPrices = {
                0,
                -1,
                Double.NaN,
                Double.POSITIVE_INFINITY
        };

        for (double invalidPrice : invalidPrices) {
            when(ticket.getBasePrice()).thenReturn(invalidPrice);

            assertThrows(
                    InvalidRequestException.class,
                    () -> management.purchaseTicket(
                            EVENT_ID,
                            ATTENDEE_ID,
                            ticket
                    )
            );
        }

        verify(ticketStore, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenEventDoesNotExist() {
        when(eventStore.findById(EVENT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        ticket
                )
        );

        verify(ticketStore, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenAttendeeDoesNotExist() {
        when(attendeeStore.findById(ATTENDEE_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        ticket
                )
        );

        verify(ticketStore, never()).save(any());
    }

    @Test
    void shouldNotExceedCapacityWhenPurchasesAreConcurrent() throws Exception {
        InMemoryEventStore concurrentEventStore = new InMemoryEventStore();
        InMemoryAttendeeStore concurrentAttendeeStore =
                new InMemoryAttendeeStore();
        InMemoryTicketStore concurrentTicketStore = new InMemoryTicketStore();

        Venue limitedVenue = new Venue(1L, "Small Hall", "Colombo", 1);
        Event limitedEvent = concurrentEventStore.save(
                new Event(null, "Limited Event", "Capacity test",
                        FIXED_NOW.plusDays(1), limitedVenue)
        );
        Attendee savedAttendee = concurrentAttendeeStore.save(
                new Attendee(null, "Test Attendee", "test@example.com")
        );

        TicketPurchaseManagement concurrentManagement =
                new TicketPurchaseManagement(
                        concurrentTicketStore,
                        concurrentEventStore,
                        concurrentAttendeeStore,
                        Ticket::calculatePrice,
                        clock
                );

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> first = executor.submit(() -> tryPurchase(
                    concurrentManagement, limitedEvent.getId(),
                    savedAttendee.getId(), ready, start));
            Future<Boolean> second = executor.submit(() -> tryPurchase(
                    concurrentManagement, limitedEvent.getId(),
                    savedAttendee.getId(), ready, start));

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            assertEquals(1, (first.get(5, TimeUnit.SECONDS) ? 1 : 0) +
                    (second.get(5, TimeUnit.SECONDS) ? 1 : 0));
            assertEquals(1, concurrentTicketStore
                    .findByEventId(limitedEvent.getId()).size());
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean tryPurchase(
            TicketPurchaseManagement concurrentManagement,
            Long eventId,
            Long attendeeId,
            CountDownLatch ready,
            CountDownLatch start) throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent purchase test timed out.");
        }

        try {
            concurrentManagement.purchaseTicket(
                    eventId,
                    attendeeId,
                    new StandardTicket(null, null, null, 100, null)
            );
            return true;
        } catch (BusinessRuleViolationException exception) {
            return false;
        }
    }

    @Test
    void shouldFindAndCalculateTicketPrice() {
        StandardTicket savedTicket = new StandardTicket(
                10L, event, attendee, 2000.0, FIXED_NOW);
        when(ticketStore.findById(10L)).thenReturn(Optional.of(savedTicket));
        when(ticketPricingRule.calculatePrice(savedTicket)).thenReturn(1800.0);

        assertSame(savedTicket, management.findTicketById(10L));
        assertEquals(1800.0, management.calculateTicketPrice(10L), 0.001);
    }

    @Test
    void shouldFindTicketsByEventAndThrowWhenEventMissing() {
        when(ticketStore.findByEventId(EVENT_ID)).thenReturn(List.of(ticket));
        assertEquals(1, management.findTicketsByEvent(EVENT_ID).size());

        when(eventStore.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> management.findTicketsByEvent(99L));
    }

    @Test
    void shouldDeleteTicketWhenNoWaitlistEntriesExist() {
        when(event.getId()).thenReturn(EVENT_ID);
        when(ticket.getEvent()).thenReturn(event);
        when(ticketStore.findById(5L)).thenReturn(Optional.of(ticket));
        when(waitlistStore.findByEventId(EVENT_ID)).thenReturn(List.of());
        when(ticketStore.deleteById(5L)).thenReturn(true);

        management.cancelTicket(5L);

        verify(ticketStore).deleteById(5L);
        verify(ticketStore, never()).save(any());
    }

    @Test
    void shouldPromoteEarliestWaitlistedAttendeeOnCancelAndRetainSubtypeAndPricing() {
        InMemoryEventStore realEventStore = new InMemoryEventStore();
        InMemoryAttendeeStore realAttendeeStore = new InMemoryAttendeeStore();
        InMemoryTicketStore realTicketStore = new InMemoryTicketStore();
        InMemoryWaitlistStore realWaitlistStore = new InMemoryWaitlistStore();

        Venue realVenue = new Venue(1L, "Theatre", "Colombo", 1);
        Event realEvent = realEventStore.save(
                new Event(null, "Gala", "Music", FIXED_NOW.plusDays(40), realVenue)
        );
        Attendee originalBuyer = realAttendeeStore.save(
                new Attendee(null, "Original Buyer", "buyer@example.com")
        );
        Attendee laterWaiter = realAttendeeStore.save(
                new Attendee(null, "Later Waiter", "later@example.com")
        );
        Attendee earliestWaiter = realAttendeeStore.save(
                new Attendee(null, "Earliest Waiter", "earliest@example.com")
        );

        Ticket vipTicket = realTicketStore.save(
                new VipTicket(null, realEvent, originalBuyer, 2000.0,
                        FIXED_NOW.minusDays(5))
        );

        realWaitlistStore.save(
                new WaitlistEntry(null, realEvent, laterWaiter,
                        FIXED_NOW.minusHours(1))
        );
        WaitlistEntry earliestEntry = realWaitlistStore.save(
                new WaitlistEntry(null, realEvent, earliestWaiter,
                        FIXED_NOW.minusHours(3))
        );

        TicketPurchaseManagement realManagement = new TicketPurchaseManagement(
                realTicketStore,
                realEventStore,
                realAttendeeStore,
                Ticket::calculatePrice,
                clock,
                realWaitlistStore
        );

        realManagement.cancelTicket(vipTicket.getId());

        Ticket reassigned = realTicketStore.findById(vipTicket.getId()).orElseThrow();
        assertInstanceOf(VipTicket.class, reassigned);
        assertEquals(2000.0, reassigned.getBasePrice(), 0.001);
        assertEquals(earliestWaiter.getId(), reassigned.getAttendee().getId());
        assertEquals(FIXED_NOW, reassigned.getPurchaseDate());

        assertTrue(realWaitlistStore.findById(earliestEntry.getId()).isEmpty());
        List<WaitlistEntry> remaining = realWaitlistStore.findByEventId(realEvent.getId());
        assertEquals(1, remaining.size());
        assertEquals(laterWaiter.getId(), remaining.get(0).getAttendee().getId());
    }

    @Test
    void shouldSkipDeletedAttendeeInWaitlistAndPromoteNextEligibleAttendee() {
        InMemoryEventStore realEventStore = new InMemoryEventStore();
        InMemoryAttendeeStore realAttendeeStore = new InMemoryAttendeeStore();
        InMemoryTicketStore realTicketStore = new InMemoryTicketStore();
        InMemoryWaitlistStore realWaitlistStore = new InMemoryWaitlistStore();

        Venue realVenue = new Venue(1L, "Hall", "Colombo", 1);
        Event realEvent = realEventStore.save(
                new Event(null, "Workshop", "Java", FIXED_NOW.plusDays(20), realVenue)
        );
        Attendee originalBuyer = realAttendeeStore.save(
                new Attendee(null, "Buyer", "buyer@example.com")
        );
        Attendee missingAttendee = new Attendee(999L, "Gone", "gone@example.com");
        Attendee nextAttendee = realAttendeeStore.save(
                new Attendee(null, "Next Eligible", "next@example.com")
        );

        Ticket concessionTicket = realTicketStore.save(
                new ConcessionTicket(null, realEvent, originalBuyer, 800.0,
                        FIXED_NOW.minusDays(2))
        );

        realWaitlistStore.save(
                new WaitlistEntry(null, realEvent, missingAttendee,
                        FIXED_NOW.minusHours(2))
        );
        realWaitlistStore.save(
                new WaitlistEntry(null, realEvent, nextAttendee,
                        FIXED_NOW.minusHours(1))
        );

        TicketPurchaseManagement realManagement = new TicketPurchaseManagement(
                realTicketStore,
                realEventStore,
                realAttendeeStore,
                Ticket::calculatePrice,
                clock,
                realWaitlistStore
        );

        realManagement.cancelTicket(concessionTicket.getId());

        Ticket reassigned = realTicketStore.findById(concessionTicket.getId())
                .orElseThrow();
        assertInstanceOf(ConcessionTicket.class, reassigned);
        assertEquals(800.0, reassigned.getBasePrice(), 0.001);
        assertEquals(nextAttendee.getId(), reassigned.getAttendee().getId());
        assertTrue(realWaitlistStore.findByEventId(realEvent.getId()).isEmpty());
    }

    @Test
    void shouldThrowWhenCancellingNonExistingTicket() {
        when(ticketStore.findById(999L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> management.cancelTicket(999L)
        );
    }

    @Test
    void shouldRecalculateEarlyBirdEligibilityUsingPromotedAllocationDate() {
        InMemoryEventStore realEventStore = new InMemoryEventStore();
        InMemoryAttendeeStore realAttendeeStore = new InMemoryAttendeeStore();
        InMemoryTicketStore realTicketStore = new InMemoryTicketStore();
        InMemoryWaitlistStore realWaitlistStore = new InMemoryWaitlistStore();

        Venue realVenue = new Venue(1L, "Hall", "Colombo", 1);
        // Event is 10 days after FIXED_NOW (inside 30-day window), even though original purchase was 40 days out.
        Event realEvent = realEventStore.save(
                new Event(null, "Tech Forum", "Talks",
                        FIXED_NOW.plusDays(10), realVenue)
        );
        Attendee originalBuyer = realAttendeeStore.save(
                new Attendee(null, "Buyer", "buyer@example.com")
        );
        Attendee waitingBuyer = realAttendeeStore.save(
                new Attendee(null, "Waiter", "waiter@example.com")
        );

        Ticket vipTicket = realTicketStore.save(
                new VipTicket(null, realEvent, originalBuyer, 1000.0,
                        FIXED_NOW.minusDays(30))
        );
        realWaitlistStore.save(
                new WaitlistEntry(null, realEvent, waitingBuyer,
                        FIXED_NOW.minusHours(1))
        );

        EarlyBirdPricingRule pricingRule = new EarlyBirdPricingRule(clock, 30, 10);
        TicketPurchaseManagement realManagement = new TicketPurchaseManagement(
                realTicketStore,
                realEventStore,
                realAttendeeStore,
                pricingRule,
                clock,
                realWaitlistStore
        );

        // Before cancellation, original purchase was 40 days before event -> 10% early-bird applies (1500 * 0.9 = 1350)
        assertEquals(1350.0, realManagement.calculateTicketPrice(vipTicket.getId()), 0.001);

        realManagement.cancelTicket(vipTicket.getId());

        // After promotion at FIXED_NOW, allocation is 10 days before event -> regular VIP price applies (1500)
        assertEquals(1500.0, realManagement.calculateTicketPrice(vipTicket.getId()), 0.001);
    }

    @Test
    void shouldPromoteLowestIdFirstWhenWaitlistTimestampsAreEqual() {
        InMemoryEventStore realEventStore = new InMemoryEventStore();
        InMemoryAttendeeStore realAttendeeStore = new InMemoryAttendeeStore();
        InMemoryTicketStore realTicketStore = new InMemoryTicketStore();
        InMemoryWaitlistStore realWaitlistStore = new InMemoryWaitlistStore();

        Venue realVenue = new Venue(1L, "Hall", "Colombo", 1);
        Event realEvent = realEventStore.save(
                new Event(null, "Summit", "Talks",
                        FIXED_NOW.plusDays(20), realVenue)
        );
        Attendee buyer = realAttendeeStore.save(
                new Attendee(null, "Buyer", "buyer@example.com")
        );
        Attendee firstInLine = realAttendeeStore.save(
                new Attendee(null, "First", "first@example.com")
        );
        Attendee secondInLine = realAttendeeStore.save(
                new Attendee(null, "Second", "second@example.com")
        );

        Ticket standardTicket = realTicketStore.save(
                new StandardTicket(null, realEvent, buyer, 1000.0,
                        FIXED_NOW.minusDays(1))
        );

        LocalDateTime sameTime = FIXED_NOW.minusHours(2);
        WaitlistEntry entry1 = realWaitlistStore.save(
                new WaitlistEntry(null, realEvent, firstInLine, sameTime)
        );
        WaitlistEntry entry2 = realWaitlistStore.save(
                new WaitlistEntry(null, realEvent, secondInLine, sameTime)
        );

        TicketPurchaseManagement realManagement = new TicketPurchaseManagement(
                realTicketStore,
                realEventStore,
                realAttendeeStore,
                Ticket::calculatePrice,
                clock,
                realWaitlistStore
        );

        realManagement.cancelTicket(standardTicket.getId());

        Ticket reassigned = realTicketStore.findById(standardTicket.getId())
                .orElseThrow();
        assertEquals(firstInLine.getId(), reassigned.getAttendee().getId());
        assertTrue(realWaitlistStore.findById(entry1.getId()).isEmpty());
        assertTrue(realWaitlistStore.findById(entry2.getId()).isPresent());
    }

    @Test
    void shouldCoordinateCancelAndJoinWaitlistConcurrently() throws Exception {
        InMemoryEventStore realEventStore = new InMemoryEventStore();
        InMemoryAttendeeStore realAttendeeStore = new InMemoryAttendeeStore();
        InMemoryTicketStore realTicketStore = new InMemoryTicketStore();
        InMemoryWaitlistStore realWaitlistStore = new InMemoryWaitlistStore();

        Venue realVenue = new Venue(1L, "Hall", "Colombo", 1);
        Event realEvent = realEventStore.save(
                new Event(null, "Concert", "Live",
                        FIXED_NOW.plusDays(20), realVenue)
        );
        Attendee originalBuyer = realAttendeeStore.save(
                new Attendee(null, "Original", "orig@example.com")
        );
        Attendee waitingBuyer = realAttendeeStore.save(
                new Attendee(null, "Waiter 1", "w1@example.com")
        );
        Attendee concurrentJoiner = realAttendeeStore.save(
                new Attendee(null, "Waiter 2", "w2@example.com")
        );

        Ticket ticket = realTicketStore.save(
                new StandardTicket(null, realEvent, originalBuyer, 1000.0,
                        FIXED_NOW.minusDays(1))
        );
        realWaitlistStore.save(
                new WaitlistEntry(null, realEvent, waitingBuyer,
                        FIXED_NOW.minusHours(3))
        );

        TicketPurchaseManagement realTicketMgmt = new TicketPurchaseManagement(
                realTicketStore,
                realEventStore,
                realAttendeeStore,
                Ticket::calculatePrice,
                clock,
                realWaitlistStore
        );
        WaitlistManagement realWaitlistMgmt = new WaitlistManagement(
                realEventStore,
                realAttendeeStore,
                realTicketStore,
                realWaitlistStore,
                clock
        );

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<?> cancelFuture = executor.submit(() -> {
                ready.countDown();
                try {
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    realTicketMgmt.cancelTicket(ticket.getId());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ex);
                }
            });

            Future<Boolean> joinFuture = executor.submit(() -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timeout");
                }
                realWaitlistMgmt.joinWaitlist(
                        realEvent.getId(), concurrentJoiner.getId());
                return true;
            });

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            cancelFuture.get(5, TimeUnit.SECONDS);
            assertTrue(joinFuture.get(5, TimeUnit.SECONDS));

            // Event stays sold out (capacity 1) with waitingBuyer promoted and concurrentJoiner waiting.
            assertEquals(1, realTicketStore.findByEventId(realEvent.getId()).size());
            assertEquals(waitingBuyer.getId(),
                    realTicketStore.findById(ticket.getId()).orElseThrow()
                            .getAttendee().getId());
            assertEquals(1, realWaitlistStore.findByEventId(realEvent.getId()).size());
            assertEquals(concurrentJoiner.getId(),
                    realWaitlistStore.findByEventId(realEvent.getId()).get(0)
                            .getAttendee().getId());
        } finally {
            executor.shutdownNow();
        }
    }
}
