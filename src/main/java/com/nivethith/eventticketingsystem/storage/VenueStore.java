package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.Venue;

import java.util.List;
import java.util.Optional;

public interface VenueStore {

    Venue save(Venue venue);

    Optional<Venue> findById(Long id);

    List<Venue> findAll();

    boolean deleteById(Long id);
}
