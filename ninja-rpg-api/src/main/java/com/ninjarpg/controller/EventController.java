package com.ninjarpg.controller;

import com.ninjarpg.domain.model.GameEvent;
import com.ninjarpg.service.EventService;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/v1/events")
public class EventController {
    private final EventService events;
    public EventController(EventService events) { this.events = events; }
    @GetMapping("/active")
    public List<GameEvent> active() { return events.active(); }
}
