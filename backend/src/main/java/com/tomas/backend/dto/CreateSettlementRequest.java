package com.tomas.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateSettlementRequest(
    @NotNull(message = "El usuario que paga es obligatorio")
    Long fromUserId,

    @NotNull(message = "El usuario que recibe es obligatorio")
    Long toUserId,

    @NotNull(message = "El monto es obligatorio")
    @Positive(message = "El monto debe ser mayor a 0")
    Long amountCents
) {}
