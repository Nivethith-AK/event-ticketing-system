package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.storage.VenueStore;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VenueManagement {

    private final VenueStore venueStore;

    public VenueManagement(VenueStore venueStore) {
        this.venueStore = venueStore;
    }

    public Venue createVenue(Venue venue) {

        validateVenue(venue);

        return venueStore.save(venue);
    }

    public Venue updateVenue(Long id, Venue updatedVenue) {

        findVenueById(id);
        validateVenue(updatedVenue);

        updatedVenue.setId(id);

        return venueStore.save(updatedVenue);
    }

    public Venue findVenueById(Long id) {

        return venueStore.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Venue not found with ID: " + id
                        )
                );
    }

    public List<Venue> findAllVenues() {
        return venueStore.findAll();
    }

    public void deleteVenue(Long id) {

        if (!venueStore.deleteById(id)) {
            throw new IllegalArgumentException(
                    "Venue not found with ID: " + id
            );
        }
    }

    private void validateVenue(Venue venue) {

        if (venue == null) {
            throw new IllegalArgumentException(
                    "Venue information is required."
            );
        }

        if (venue.getName() == null ||
                venue.getName().isBlank()) {
            throw new IllegalArgumentException(
                    "Venue name is required."
            );
        }

        if (venue.getLocation() == null ||
                venue.getLocation().isBlank()) {
            throw new IllegalArgumentException(
                    "Venue location is required."
            );
        }

        if (venue.getCapacity() <= 0) {
            throw new IllegalArgumentException(
                    "Venue capacity must be greater than zero."
            );
        }
    }
}
