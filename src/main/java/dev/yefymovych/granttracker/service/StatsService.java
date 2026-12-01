package dev.yefymovych.granttracker.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.dto.SummaryResponse;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository;

@Service
@Transactional(readOnly = true)
public class StatsService {

    private final GrantApplicationRepository applicationRepository;

    public StatsService(GrantApplicationRepository applicationRepository) {
        this.applicationRepository = applicationRepository;
    }

    /** The database does the counting and summing; this method only reshapes the rows. */
    public SummaryResponse summary() {
        // Start with 0 for every status so the JSON always lists all of them.
        Map<ApplicationStatus, Long> byStatus = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            byStatus.put(status, 0L);
        }
        applicationRepository.countByStatus().forEach(row -> byStatus.put(row.getStatus(), row.getTotal()));

        List<SummaryResponse.CurrencyTotals> totals = applicationRepository.sumAmountsByCurrency().stream()
                .map(row -> new SummaryResponse.CurrencyTotals(row.getCurrency(), money(row.getTotalRequested()), money(row.getTotalApproved())))
                .toList();
        return new SummaryResponse(byStatus, totals);
    }

    /** A SUM over zero matching rows can come back as 0 instead of 0.00; make the scale uniform. */
    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
