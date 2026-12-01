package dev.yefymovych.granttracker.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import dev.yefymovych.granttracker.domain.ApplicationStatus;

public record SummaryResponse(
        Map<ApplicationStatus, Long> applicationsByStatus,
        List<CurrencyTotals> amountsByCurrency) {

    /** totalRequested excludes withdrawn applications; totalApproved counts APPROVED only. */
    public record CurrencyTotals(String currency, BigDecimal totalRequested, BigDecimal totalApproved) {
    }
}
