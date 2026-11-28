package com.example.billing.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "billing_accounts")
public class BillingAccount {

    public enum Plan { FREE, PRO }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long userId;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Plan plan = Plan.FREE;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected BillingAccount() {
    }

    public BillingAccount(Long userId, String email) {
        this.userId = userId;
        this.email = email;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getEmail() { return email; }
    public Plan getPlan() { return plan; }
    public Instant getCreatedAt() { return createdAt; }
}
