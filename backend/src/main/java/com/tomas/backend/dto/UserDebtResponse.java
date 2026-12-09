package com.tomas.backend.dto;

import java.util.List;

public record UserDebtResponse(
    Long groupId,
    String groupName,
    Long totalOwedCents,
    List<TransferResponse> transfers
) {}
