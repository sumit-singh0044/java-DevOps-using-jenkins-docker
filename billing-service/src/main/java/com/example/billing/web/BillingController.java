package com.example.billing.web;

import com.example.billing.model.BillingAccount;
import com.example.billing.service.BillingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/billing")
public class BillingController {

    private final BillingService service;

    public BillingController(BillingService service) {
        this.service = service;
    }

    @GetMapping("/accounts")
    public List<BillingAccount> all() {
        return service.findAll();
    }

    @GetMapping("/accounts/{userId}")
    public BillingAccount byUserId(@PathVariable Long userId) {
        return service.findByUserId(userId);
    }
}
