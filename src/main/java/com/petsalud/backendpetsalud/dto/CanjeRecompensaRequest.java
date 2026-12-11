package com.petsalud.backendpetsalud.dto;

import jakarta.validation.constraints.*;
import io.swagger.v3.oas.annotations.media.Schema;

/** Cantidad solicitada; el servidor consulta el saldo y nunca acepta un saldo del cliente. */
public record CanjeRecompensaRequest(
        @NotNull @Min(1) @Max(10000)
        @Schema(description = "Puntos que se descontarán del saldo de esta recompensa", example = "40", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer puntos) {}
