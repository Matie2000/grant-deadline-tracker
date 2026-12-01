package dev.yefymovych.granttracker.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.dto.SummaryResponse;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository.CurrencyTotals;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository.StatusCount;

/** The SQL itself is tested in GrantApplicationRepositoryTest; here only the reshaping of the rows. */
class StatsServiceTest {

    private final GrantApplicationRepository repository = mock(GrantApplicationRepository.class);
    private final StatsService service = new StatsService(repository);

    @Test
    void statusesWithoutApplicationsAreReportedAsZero() {
        StatusCount drafts = mock(StatusCount.class);
        when(drafts.getStatus()).thenReturn(ApplicationStatus.DRAFT);
        when(drafts.getTotal()).thenReturn(3L);
        when(repository.countByStatus()).thenReturn(List.of(drafts));

        SummaryResponse summary = service.summary();

        assertThat(summary.applicationsByStatus()).hasSize(ApplicationStatus.values().length);
        assertThat(summary.applicationsByStatus()).containsEntry(ApplicationStatus.DRAFT, 3L);
        assertThat(summary.applicationsByStatus()).containsEntry(ApplicationStatus.APPROVED, 0L);
    }

    @Test
    void amountsAlwaysHaveTwoDecimals() {
        CurrencyTotals row = mock(CurrencyTotals.class);
        when(row.getCurrency()).thenReturn("EUR");
        when(row.getTotalRequested()).thenReturn(new BigDecimal("1200.5"));
        when(row.getTotalApproved()).thenReturn(BigDecimal.ZERO);
        when(repository.sumAmountsByCurrency()).thenReturn(List.of(row));

        SummaryResponse summary = service.summary();

        assertThat(summary.amountsByCurrency()).singleElement().satisfies(totals -> {
            assertThat(totals.totalRequested()).hasToString("1200.50");
            assertThat(totals.totalApproved()).hasToString("0.00");
        });
    }
}
