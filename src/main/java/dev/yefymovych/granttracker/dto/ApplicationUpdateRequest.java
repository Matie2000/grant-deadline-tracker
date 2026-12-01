package dev.yefymovych.granttracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Body of PUT /api/applications/{id}. Neither the programme nor the status can be changed
 * here: the status only moves through the transitions endpoint, so the workflow rules
 * cannot be bypassed.
 */
public record ApplicationUpdateRequest(
        @NotBlank @Size(max = 200) String title,
        @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal requestedAmount,
        @NotBlank @Size(max = 100) String ownerName,
        LocalDate internalDeadline,
        @Size(max = 2000) String notes) {
}
