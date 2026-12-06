package com.tomas.backend.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "expenses")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String description;

    @Column(name = "amount_cents", nullable = false)
    private Long amountCents;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private ExpenseGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paid_by_id", nullable = false)
    private User paidBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Expense() {}

    public Expense(String description, Long amountCents, ExpenseGroup group, User paidBy) {
        this.description = description;
        this.amountCents = amountCents;
        this.group = group;
        this.paidBy = paidBy;
    }

    public Long getId() { return id; }
    public String getDescription() { return description; }
    public Long getAmountCents() { return amountCents; }
    public ExpenseGroup getGroup() { return group; }
    public User getPaidBy() { return paidBy; }
    public Instant getCreatedAt() { return createdAt; }
}
