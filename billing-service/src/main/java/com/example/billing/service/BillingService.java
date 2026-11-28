package com.example.billing.service;

import com.example.billing.model.BillingAccount;
import com.example.billing.repo.BillingAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class BillingService {

    private static final Logger log = LoggerFactory.getLogger(BillingService.class);

    private final BillingAccountRepository repository;

    public BillingService(BillingAccountRepository repository) {
        this.repository = repository;
    }

    /** Idempotent: a repeated notification for the same user is ignored. */
    @Transactional
    public BillingAccount createAccountForUser(Long userId, String email) {
        return repository.findByUserId(userId).orElseGet(() -> {
            BillingAccount account = repository.save(new BillingAccount(userId, email));
            log.info("Billing account {} created for user {} ({}) on plan {}",
                    account.getId(), userId, email, account.getPlan());
            return account;
        });
    }

    @Transactional(readOnly = true)
    public List<BillingAccount> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public BillingAccount findByUserId(Long userId) {
        return repository.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Billing account not found"));
    }
}
