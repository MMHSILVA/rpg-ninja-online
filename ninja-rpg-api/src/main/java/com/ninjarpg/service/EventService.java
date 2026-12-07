package com.ninjarpg.service;

import com.ninjarpg.domain.model.GameEvent;
import com.ninjarpg.repository.GameEventRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/** Eventos temporários ativos no momento. */
@Service
public class EventService {
    private final GameEventRepository events;
    public EventService(GameEventRepository events) { this.events = events; }
    public List<GameEvent> active() {
        Instant now = Instant.now();
        return events.findByStartAtLessThanEqualAndEndAtGreaterThanEqual(now, now);
    }
}
