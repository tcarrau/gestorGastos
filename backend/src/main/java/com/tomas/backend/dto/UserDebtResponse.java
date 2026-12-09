package com.tomas.backend.dto;

import com.tomas.backend.model.Expense;
import com.tomas.backend.model.ExpenseSplit;

import java.time.Instant;

public record UserDebtResponse(
    Long splitId,
    Long expenseId,
    String expenseDescription,
    Long groupId,
    String groupName,
    UserSummary owedTo,
    Long owedCents,
    Instant createdAt
) {
    public static UserDebtResponse from(ExpenseSplit split) {
        Expense expense = split.getExpense();
        return new UserDebtResponse(
            split.getId(),
            expense.getId(),
            expense.getDescription(),
            expense.getGroup().getId(),
            expense.getGroup().getName(),
            UserSummary.from(expense.getPaidBy()),
            split.getOwedCents(),
            expense.getCreatedAt()
        );
    }
}
