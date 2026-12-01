package dev.yefymovych.granttracker.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.domain.GrantApplication;

public record ApplicationResponse(
        Long id,
        Long programmeId,
        String programmeName,
        String currency,
        String title,
        BigDecimal requestedAmount,
        String ownerName,
        ApplicationStatus status,
        LocalDate internalDeadline,
        Instant submittedAt,
        String notes) {

    /** Must be called inside a transaction: it reads the lazily loaded programme. */
    public static ApplicationResponse from(GrantApplication a) {
        return new ApplicationResponse(a.getId(), a.getProgramme().getId(), a.getProgramme().getName(),
                a.getProgramme().getCurrency(), a.getTitle(), a.getRequestedAmount(), a.getOwnerName(),
                a.getStatus(), a.getInternalDeadline(), a.getSubmittedAt(), a.getNotes());
    }
}
