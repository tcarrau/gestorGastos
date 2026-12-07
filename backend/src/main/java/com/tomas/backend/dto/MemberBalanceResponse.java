package com.tomas.backend.dto;

public record MemberBalanceResponse(
    UserSummary user,
    Long totalPaidCents,
    Long totalOwedCents,
    Long netBalanceCents
) {}
