package com.tomas.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

public record AddExpenseRequest(
    @NotBlank(message = "La descripción es obligatoria")
    String description,

    @NotNull(message = "El monto es obligatorio")
    @Positive(message = "El monto debe ser mayor a 0")
    Long amountCents,

    @NotNull(message = "La persona que pagó es obligatoria")
    Long paidById,

    @NotEmpty(message = "Debe haber al menos un participante")
    List<@NotNull(message = "El ID de participante no puede ser nulo") Long> participantIds
) {}
