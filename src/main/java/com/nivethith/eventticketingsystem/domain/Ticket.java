package com.nivethith.eventticketingsystem.domain;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "ticketType"
)
@JsonSubTypes({
        @JsonSubTypes.Type(value = StandardTicket.class, name = "STANDARD"),
        @JsonSubTypes.Type(value = VipTicket.class, name = "VIP"),
        @JsonSubTypes.Type(value = ConcessionTicket.class, name = "CONCESSION")
})
public abstract class Ticket {

    private Long id;
    private Event event;
    private Attendee attendee;
    private double basePrice;
    private LocalDateTime purchaseDate;

    public Ticket() {
    }

    public Ticket(Long id, Event event, Attendee attendee,
                  double basePrice, LocalDateTime purchaseDate) {
        this.id = id;
        this.event = event;
        this.attendee = attendee;
        this.basePrice = basePrice;
        this.purchaseDate = purchaseDate;
    }

    public abstract double calculatePrice();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Event getEvent() {
        return event;
    }

    public void setEvent(Event event) {
        this.event = event;
    }

    public Attendee getAttendee() {
        return attendee;
    }

    public void setAttendee(Attendee attendee) {
        this.attendee = attendee;
    }

    public double getBasePrice() {
        return basePrice;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    public LocalDateTime getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(LocalDateTime purchaseDate) {
        this.purchaseDate = purchaseDate;
    }
}
