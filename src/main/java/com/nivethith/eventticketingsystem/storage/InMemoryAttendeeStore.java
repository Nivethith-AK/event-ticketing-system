package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.Attendee;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class InMemoryAttendeeStore implements AttendeeStore {

    private final Map<Long, Attendee> attendees = new HashMap<>();

    private long nextId = 1;

    @Override
    public synchronized Attendee save(Attendee attendee) {

        if (attendee.getId() == null) {
            attendee.setId(nextId++);
        } else if (attendee.getId() >= nextId) {
            nextId = attendee.getId() + 1;
        }

        attendees.put(attendee.getId(), attendee);

        return attendee;
    }

    @Override
    public synchronized Optional<Attendee> findById(Long id) {
        return Optional.ofNullable(attendees.get(id));
    }

    @Override
    public synchronized List<Attendee> findAll() {
        return new ArrayList<>(attendees.values());
    }

    @Override
    public synchronized boolean deleteById(Long id) {
        return attendees.remove(id) != null;
    }
}
