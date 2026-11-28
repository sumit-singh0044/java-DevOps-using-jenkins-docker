package com.example.billing.web;

import com.example.billing.service.BillingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Internal endpoint: NOT exposed via the API gateway. */
@RestController
@RequestMapping("/internal/events")
public class UserEventController {

    private final BillingService service;

    public UserEventController(BillingService service) {
        this.service = service;
    }

    @PostMapping("/user-created")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void userCreated(@Valid @RequestBody UserCreatedEvent event) {
        service.createAccountForUser(event.userId(), event.email());
    }
}
