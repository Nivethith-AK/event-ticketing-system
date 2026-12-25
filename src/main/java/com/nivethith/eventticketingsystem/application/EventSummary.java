package com.nivethith.eventticketingsystem.application;

public record EventSummary(
        long totalEvents,
        long totalVenues,
        long totalCapacity,
        long totalTicketsSold,
        long availableTickets
) {
    public EventSummary(long totalEvents, long totalVenues) {
        this(totalEvents, totalVenues, 0L, 0L, 0L);
    }
}