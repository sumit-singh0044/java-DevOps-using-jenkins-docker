package com.example.user.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.client.RestClient;

/**
 * Notifies the billing service AFTER the user row is committed,
 * on a separate thread so registration never blocks on billing.
 */
@Component
public class BillingNotifier {

    private static final Logger log = LoggerFactory.getLogger(BillingNotifier.class);

    private final RestClient client;

    public BillingNotifier(RestClient.Builder builder,
                           @Value("${billing.service.url}") String billingUrl) {
        this.client = builder.baseUrl(billingUrl).build();
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onUserCreated(UserCreatedEvent event) {
        try {
            client.post()
                    .uri("/internal/events/user-created")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(event)
                    .retrieve()
                    .toBodilessEntity();
            log.info("Billing notified for user id={}", event.userId());
        } catch (Exception ex) {
            // In production: outbox pattern / Kafka / retry. Kept simple here.
            log.error("Could not notify billing for user id={}: {}", event.userId(), ex.getMessage());
        }
    }
}
