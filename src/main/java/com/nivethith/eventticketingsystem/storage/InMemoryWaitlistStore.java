package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.WaitlistEntry;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class InMemoryWaitlistStore implements WaitlistStore {

    private final Map<Long, WaitlistEntry> entries = new LinkedHashMap<>();

    private long nextId = 1;

    @Override
    public synchronized WaitlistEntry save(WaitlistEntry entry) {

        if (entry.getId() == null) {
            entry.setId(nextId++);
        } else if (entry.getId() >= nextId) {
            nextId = entry.getId() + 1;
        }

        entries.put(entry.getId(), entry);

        return entry;
    }

    @Override
    public synchronized Optional<WaitlistEntry> findById(Long id) {
        return Optional.ofNullable(entries.get(id));
    }

    @Override
    public synchronized List<WaitlistEntry> findAll() {
        return new ArrayList<>(entries.values());
    }

    @Override
    public synchronized List<WaitlistEntry> findByEventId(Long eventId) {

        return entries.values().stream()
                .filter(entry -> entry.getEvent() != null
                        && entry.getEvent().getId() != null
                        && entry.getEvent().getId().equals(eventId))
                .toList();
    }

    @Override
    public synchronized boolean deleteById(Long id) {
        return entries.remove(id) != null;
    }
}