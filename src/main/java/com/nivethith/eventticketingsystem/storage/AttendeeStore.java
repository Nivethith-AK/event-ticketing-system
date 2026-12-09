package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.Attendee;

import java.util.List;
import java.util.Optional;

public interface AttendeeStore {

    Attendee save(Attendee attendee);

    Optional<Attendee> findById(Long id);

    List<Attendee> findAll();

    boolean deleteById(Long id);
}
