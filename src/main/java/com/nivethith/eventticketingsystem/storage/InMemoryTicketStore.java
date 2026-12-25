package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.Ticket;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
public class InMemoryTicketStore implements TicketStore {

    private final Map<Long, Ticket> tickets = new HashMap<>();

    private long nextId = 1;

    @Override
    public synchronized Ticket save(Ticket ticket) {

        if (ticket.getId() == null) {
            ticket.setId(nextId++);
        } else if (ticket.getId() >= nextId) {
            nextId = ticket.getId() + 1;
        }

        tickets.put(ticket.getId(), ticket);

        return ticket;
    }

    @Override
    public synchronized Optional<Ticket> findById(Long id) {
        return Optional.ofNullable(tickets.get(id));
    }

    @Override
    public synchronized List<Ticket> findAll() {
        return new ArrayList<>(tickets.values());
    }

    @Override
    public synchronized boolean deleteById(Long id) {
        return tickets.remove(id) != null;
    }

    @Override
    public synchronized List<Ticket> findByEventId(Long eventId) {

        return tickets.values()
                .stream()
                .filter(ticket -> ticket.getEvent() != null
                        && ticket.getEvent().getId() != null
                        && ticket.getEvent().getId().equals(eventId))
                .collect(Collectors.toList());
    }
}
