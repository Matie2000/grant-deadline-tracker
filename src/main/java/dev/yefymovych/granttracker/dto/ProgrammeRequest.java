package dev.yefymovych.granttracker.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import dev.yefymovych.granttracker.domain.ProgrammeStatus;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Body of POST and PUT /api/programmes. If status is omitted a new programme is OPEN. */
public record ProgrammeRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 200) String donor,
        @Size(max = 500) @Pattern(regexp = "^https?://\\S+$", message = "must be an http or https URL") String url,
        @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal maxAmount,
        @NotBlank @Pattern(regexp = "^[A-Z]{3}$", message = "must be a 3-letter upper-case ISO currency code") String currency,
        @NotNull LocalDate applicationDeadline,
        ProgrammeStatus status) {
}
