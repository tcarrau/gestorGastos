package com.tomas.backend.dto;

public record TransferResponse(
    UserSummary fromUser,
    UserSummary toUser,
    Long amountCents
) {}
