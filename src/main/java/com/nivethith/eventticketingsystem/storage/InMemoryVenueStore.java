package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.Venue;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class InMemoryVenueStore implements VenueStore {

    private final Map<Long, Venue> venues = new HashMap<>();

    private long nextId = 1;

    @Override
    public synchronized Venue save(Venue venue) {

        if (venue.getId() == null) {
            venue.setId(nextId++);
        } else if (venue.getId() >= nextId) {
            nextId = venue.getId() + 1;
        }

        venues.put(venue.getId(), venue);

        return venue;
    }

    @Override
    public synchronized Optional<Venue> findById(Long id) {
        return Optional.ofNullable(venues.get(id));
    }

    @Override
    public synchronized List<Venue> findAll() {
        return new ArrayList<>(venues.values());
    }

    @Override
    public synchronized boolean deleteById(Long id) {
        return venues.remove(id) != null;
    }
}
