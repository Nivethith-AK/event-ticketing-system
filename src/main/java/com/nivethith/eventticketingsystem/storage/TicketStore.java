package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.Ticket;

import java.util.List;
import java.util.Optional;

public interface TicketStore {

    Ticket save(Ticket ticket);

    Optional<Ticket> findById(Long id);

    List<Ticket> findAll();

    boolean deleteById(Long id);

    List<Ticket> findByEventId(Long eventId);
}
