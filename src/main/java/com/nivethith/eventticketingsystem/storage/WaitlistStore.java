package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.WaitlistEntry;

import java.util.List;
import java.util.Optional;

public interface WaitlistStore {

    WaitlistEntry save(WaitlistEntry entry);

    Optional<WaitlistEntry> findById(Long id);

    List<WaitlistEntry> findAll();

    List<WaitlistEntry> findByEventId(Long eventId);

    boolean deleteById(Long id);
}