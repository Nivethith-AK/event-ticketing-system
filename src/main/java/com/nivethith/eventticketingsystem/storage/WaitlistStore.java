package com.nivethith.eventticketingsystem.storage;

import com.nivethith.eventticketingsystem.domain.WaitlistEntry;

import java.util.List;

public interface WaitlistStore {

    WaitlistEntry save(WaitlistEntry entry);

    List<WaitlistEntry> findAll();

    List<WaitlistEntry> findByEventId(Long eventId);
}