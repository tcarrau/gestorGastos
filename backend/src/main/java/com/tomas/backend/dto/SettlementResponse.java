package com.tomas.backend.dto;

import com.tomas.backend.model.Settlement;

import java.time.Instant;

public record SettlementResponse(
    Long id,
    Long groupId,
    UserSummary fromUser,
    UserSummary toUser,
    Long amountCents,
    Instant paidAt
) {
    public static SettlementResponse from(Settlement settlement) {
        return new SettlementResponse(
            settlement.getId(),
            settlement.getGroup().getId(),
            UserSummary.from(settlement.getFromUser()),
            UserSummary.from(settlement.getToUser()),
            settlement.getAmountCents(),
            settlement.getPaidAt()
        );
    }
}
