package com.tomas.backend.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "settlements")
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private ExpenseGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_user_id", nullable = false)
    private User fromUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_user_id", nullable = false)
    private User toUser;

    @Column(name = "amount_cents", nullable = false)
    private Long amountCents;

    @Column(name = "paid_at", nullable = false, updatable = false)
    private Instant paidAt = Instant.now();

    protected Settlement() {}

    public Settlement(ExpenseGroup group, User fromUser, User toUser, Long amountCents) {
        this.group = group;
        this.fromUser = fromUser;
        this.toUser = toUser;
        this.amountCents = amountCents;
    }

    public Long getId() { return id; }
    public ExpenseGroup getGroup() { return group; }
    public User getFromUser() { return fromUser; }
    public User getToUser() { return toUser; }
    public Long getAmountCents() { return amountCents; }
    public Instant getPaidAt() { return paidAt; }
}
