package com.tomas.backend.dto;

import com.tomas.backend.model.Expense;
import com.tomas.backend.model.ExpenseSplit;

import java.time.Instant;
import java.util.List;

public record ExpenseResponse(
    Long id,
    Long groupId,
    String description,
    Long amountCents,
    Long paidById,
    String paidByName,
    Instant createdAt,
    List<ExpenseSplitResponse> splits
) {
    public static ExpenseResponse from(Expense expense, List<ExpenseSplit> splits) {
        return new ExpenseResponse(
            expense.getId(),
            expense.getGroup().getId(),
            expense.getDescription(),
            expense.getAmountCents(),
            expense.getPaidBy().getId(),
            expense.getPaidBy().getNombre(),
            expense.getCreatedAt(),
            splits.stream().map(ExpenseSplitResponse::from).toList()
        );
    }
}
