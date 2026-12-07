package com.tomas.backend.dto;

import java.util.List;

public record GroupBalanceResponse(
    Long groupId,
    List<MemberBalanceResponse> balances,
    List<TransferResponse> transfers
) {}
