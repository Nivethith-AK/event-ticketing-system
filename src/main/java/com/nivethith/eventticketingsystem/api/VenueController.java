package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.application.VenueManagement;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/venues")
public class VenueController {

    private final VenueManagement venueManagement;

    public VenueController(VenueManagement venueManagement) {
        this.venueManagement = venueManagement;
    }

    @Operation(summary = "Get all venues")
    @GetMapping
    public List<Venue> getAllVenues() {
        return venueManagement.findAllVenues();
    }

    @Operation(summary = "Get a venue by ID")
    @GetMapping("/{id}")
    public Venue getVenueById(@PathVariable Long id) {
        return venueManagement.findVenueById(id);
    }

    @Operation(summary = "Create a new venue")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Venue createVenue(@RequestBody Venue venue) {
        return venueManagement.createVenue(venue);
    }

    @Operation(summary = "Update an existing venue")
    @PutMapping("/{id}")
    public Venue updateVenue(
            @PathVariable Long id,
            @RequestBody Venue venue) {
        return venueManagement.updateVenue(id, venue);
    }

    @Operation(summary = "Delete a venue")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVenue(@PathVariable Long id) {
        venueManagement.deleteVenue(id);
    }
}

