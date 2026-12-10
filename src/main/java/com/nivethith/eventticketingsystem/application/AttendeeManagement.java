package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AttendeeManagement {

    private final AttendeeStore attendeeStore;

    public AttendeeManagement(AttendeeStore attendeeStore) {
        this.attendeeStore = attendeeStore;
    }

    public Attendee registerAttendee(Attendee attendee) {

        validateAttendee(attendee);

        attendee.setId(null);

        return attendeeStore.save(attendee);
    }

    public Attendee updateAttendee(
            Long id,
            Attendee updatedAttendee
    ) {

        findAttendeeById(id);
        validateAttendee(updatedAttendee);

        updatedAttendee.setId(id);

        return attendeeStore.save(updatedAttendee);
    }

    public Attendee findAttendeeById(Long id) {

        return attendeeStore.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Attendee not found with ID: " + id
                        )
                );
    }

    public List<Attendee> findAllAttendees() {
        return attendeeStore.findAll();
    }

    public void deleteAttendee(Long id) {

        if (!attendeeStore.deleteById(id)) {
            throw new ResourceNotFoundException(
                    "Attendee not found with ID: " + id
            );
        }
    }

    private void validateAttendee(Attendee attendee) {

        if (attendee == null) {
            throw new InvalidRequestException(
                    "Attendee information is required."
            );
        }

        if (attendee.getFullName() == null ||
                attendee.getFullName().isBlank()) {
            throw new InvalidRequestException(
                    "Attendee name is required."
            );
        }

        if (attendee.getEmail() == null ||
                !attendee.getEmail().matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
                )) {
            throw new InvalidRequestException(
                    "A valid attendee email address is required."
            );
        }
    }
}
