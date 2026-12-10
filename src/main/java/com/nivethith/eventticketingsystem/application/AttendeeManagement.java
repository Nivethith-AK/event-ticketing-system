package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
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
                        new IllegalArgumentException(
                                "Attendee not found with ID: " + id
                        )
                );
    }

    public List<Attendee> findAllAttendees() {
        return attendeeStore.findAll();
    }

    public void deleteAttendee(Long id) {

        if (!attendeeStore.deleteById(id)) {
            throw new IllegalArgumentException(
                    "Attendee not found with ID: " + id
            );
        }
    }

    private void validateAttendee(Attendee attendee) {

        if (attendee == null) {
            throw new IllegalArgumentException(
                    "Attendee information is required."
            );
        }

        if (attendee.getFullName() == null ||
                attendee.getFullName().isBlank()) {
            throw new IllegalArgumentException(
                    "Attendee name is required."
            );
        }

        if (attendee.getEmail() == null ||
                !attendee.getEmail().matches(
                        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"
                )) {
            throw new IllegalArgumentException(
                    "A valid attendee email address is required."
            );
        }
    }
}
