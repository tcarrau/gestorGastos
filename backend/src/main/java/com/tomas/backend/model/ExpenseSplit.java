package com.tomas.backend.model;

import jakarta.persistence.*;

@Entity
@Table(
    name = "expense_splits",
    uniqueConstraints = @UniqueConstraint(columnNames = {"expense_id", "user_id"})
)
public class ExpenseSplit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expense_id", nullable = false)
    private Expense expense;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "owed_cents", nullable = false)
    private Long owedCents;

    protected ExpenseSplit() {}

    public ExpenseSplit(Expense expense, User user, Long owedCents) {
        this.expense = expense;
        this.user = user;
        this.owedCents = owedCents;
    }

    public Long getId() { return id; }
    public Expense getExpense() { return expense; }
    public User getUser() { return user; }
    public Long getOwedCents() { return owedCents; }
}
