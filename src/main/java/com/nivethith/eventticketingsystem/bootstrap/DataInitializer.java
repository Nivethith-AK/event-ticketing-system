package com.nivethith.eventticketingsystem.bootstrap;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.ConcessionTicket;
import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.StandardTicket;
import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.domain.VipTicket;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.VenueStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final VenueStore venueStore;
    private final AttendeeStore attendeeStore;
    private final EventStore eventStore;
    private final TicketStore ticketStore;
    private final Clock clock;

    public DataInitializer(
            VenueStore venueStore,
            AttendeeStore attendeeStore,
            EventStore eventStore,
            TicketStore ticketStore,
            Clock clock
    ) {
        this.venueStore = venueStore;
        this.attendeeStore = attendeeStore;
        this.eventStore = eventStore;
        this.ticketStore = ticketStore;
        this.clock = clock;
    }

    @Override
    public void run(String... args) {

        if (!venueStore.findAll().isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now(clock);

        // Create five venues.
        Venue venue1 = venueStore.save(
                new Venue(null, "Colombo Convention Centre",
                        "Colombo", 1000));

        Venue venue2 = venueStore.save(
                new Venue(null, "Nelum Pokuna Theatre",
                        "Colombo", 800));

        Venue venue3 = venueStore.save(
                new Venue(null, "Sugathadasa Stadium",
                        "Colombo", 5000));

        Venue venue4 = venueStore.save(
                new Venue(null, "Kandy City Hall",
                        "Kandy", 600));

        Venue venue5 = venueStore.save(
                new Venue(null, "Galle Cultural Centre",
                        "Galle", 400));

        // Create five attendees.
        Attendee attendee1 = attendeeStore.save(
                new Attendee(null, "Kamal Perera",
                        "kamal@example.com"));

        Attendee attendee2 = attendeeStore.save(
                new Attendee(null, "Nimal Fernando",
                        "nimal@example.com"));

        Attendee attendee3 = attendeeStore.save(
                new Attendee(null, "Amaya Silva",
                        "amaya@example.com"));

        Attendee attendee4 = attendeeStore.save(
                new Attendee(null, "Sahan Jayawardena",
                        "sahan@example.com"));

        Attendee attendee5 = attendeeStore.save(
                new Attendee(null, "Tharushi De Silva",
                        "tharushi@example.com"));

        // Create five future events.
        Event event1 = eventStore.save(
                new Event(null, "Sri Lankan Music Festival",
                        "A live music festival featuring local artists.",
                        now.plusDays(45), venue1));

        Event event2 = eventStore.save(
                new Event(null, "Technology Innovation Summit",
                        "A conference about emerging technologies.",
                        now.plusDays(60), venue2));

        Event event3 = eventStore.save(
                new Event(null, "International Sports Event",
                        "A major sporting event.",
                        now.plusDays(75), venue3));

        Event event4 = eventStore.save(
                new Event(null, "Kandy Cultural Celebration",
                        "A celebration of Sri Lankan culture.",
                        now.plusDays(90), venue4));

        Event event5 = eventStore.save(
                new Event(null, "Southern Food Festival",
                        "A festival showcasing southern cuisine.",
                        now.plusDays(120), venue5));

        // Create five sample tickets.
        // These are initial records, not new purchases.

        Ticket ticket1 = new StandardTicket(
                null, event1, attendee1, 5000.00, now);

        Ticket ticket2 = new VipTicket(
                null, event2, attendee2, 12000.00, now);

        Ticket ticket3 = new ConcessionTicket(
                null, event3, attendee3, 4000.00, now);

        Ticket ticket4 = new StandardTicket(
                null, event4, attendee4, 3500.00, now);

        Ticket ticket5 = new VipTicket(
                null, event5, attendee5, 15000.00, now);

        ticketStore.save(ticket1);
        ticketStore.save(ticket2);
        ticketStore.save(ticket3);
        ticketStore.save(ticket4);
        ticketStore.save(ticket5);
    }
}
