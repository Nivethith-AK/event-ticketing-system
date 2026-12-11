package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.WaitlistEntry;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class InMemoryWaitlistStore implements WaitlistStore {

    private final Map<Long, WaitlistEntry> entries = new HashMap<>();

    private long nextId = 1;

    @Override
    public WaitlistEntry save(WaitlistEntry entry) {

        if (entry.getId() == null) {
            entry.setId(nextId++);
        } else if (entry.getId() >= nextId) {
            nextId = entry.getId() + 1;
        }

        entries.put(entry.getId(), entry);

        return entry;
    }

    @Override
    public List<WaitlistEntry> findAll() {
        return new ArrayList<>(entries.values());
    }

    @Override
    public List<WaitlistEntry> findByEventId(Long eventId) {

        return entries.values().stream()
                .filter(entry -> entry.getEvent().getId().equals(eventId))
                .toList();
    }
}