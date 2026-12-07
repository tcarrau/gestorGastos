package com.tomas.backend.dto;

import com.tomas.backend.model.ExpenseSplit;

public record ExpenseSplitResponse(
    Long userId,
    String userName,
    Long owedCents
) {
    public static ExpenseSplitResponse from(ExpenseSplit split) {
        return new ExpenseSplitResponse(
            split.getUser().getId(),
            split.getUser().getNombre(),
            split.getOwedCents()
        );
    }
}
