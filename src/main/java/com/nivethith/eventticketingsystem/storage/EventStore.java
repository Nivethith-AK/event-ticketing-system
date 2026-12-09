package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.Event;

import java.util.List;
import java.util.Optional;

public interface EventStore {

    Event save(Event event);

    Optional<Event> findById(Long id);

    List<Event> findAll();

    boolean deleteById(Long id);
}
