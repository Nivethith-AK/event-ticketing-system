package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.Event;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class InMemoryEventStore implements EventStore {

    private final Map<Long, Event> events = new HashMap<>();

    private long nextId = 1;

    @Override
    public synchronized Event save(Event event) {

        if (event.getId() == null) {
            event.setId(nextId++);
        } else if (event.getId() >= nextId) {
            nextId = event.getId() + 1;
        }

        events.put(event.getId(), event);

        return event;
    }

    @Override
    public synchronized Optional<Event> findById(Long id) {
        return Optional.ofNullable(events.get(id));
    }

    @Override
    public synchronized List<Event> findAll() {
        return new ArrayList<>(events.values());
    }

    @Override
    public synchronized boolean deleteById(Long id) {
        return events.remove(id) != null;
    }
}
