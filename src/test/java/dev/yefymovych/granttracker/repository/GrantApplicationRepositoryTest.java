package dev.yefymovych.granttracker.repository;

import static dev.yefymovych.granttracker.Fixtures.TODAY;
import static dev.yefymovych.granttracker.Fixtures.application;
import static dev.yefymovych.granttracker.Fixtures.programme;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.domain.FundingProgramme;
import dev.yefymovych.granttracker.domain.GrantApplication;
import dev.yefymovych.granttracker.domain.ProgrammeStatus;
import jakarta.persistence.EntityManager;

/**
 * Runs the real queries against H2 in PostgreSQL mode with the real Flyway schema
 * (replace = NONE keeps our datasource instead of swapping in a default embedded one).
 * Each test is rolled back automatically.
 */
@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:repository-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH", showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class GrantApplicationRepositoryTest {

    private static final EnumSet<ApplicationStatus> PREPARING = EnumSet.of(ApplicationStatus.DRAFT, ApplicationStatus.IN_REVIEW);

    @Autowired
    private GrantApplicationRepository applicationRepository;
    @Autowired
    private FundingProgrammeRepository programmeRepository;
    @Autowired
    private EntityManager entityManager;

    private FundingProgramme saveProgramme(String name, ProgrammeStatus status, String currency) {
        return programmeRepository.save(programme(name, TODAY.plusDays(60), status, currency));
    }

    private GrantApplication saveApplication(FundingProgramme programme, ApplicationStatus status, String amount,
                                             String owner) {
        return applicationRepository.save(application(programme, status, amount, owner, null));
    }

    /** Writes pending changes and empties the persistence context so the next query really hits the database. */
    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void upcomingInternalDeadlinesIncludeBothBoundariesAndExcludeOutsideDates() {
        FundingProgramme programme = saveProgramme("Call", ProgrammeStatus.OPEN, "EUR");
        applicationRepository.save(application(programme, ApplicationStatus.DRAFT, "100", "A", TODAY.minusDays(1)));
        GrantApplication onToday = applicationRepository.save(application(programme, ApplicationStatus.DRAFT, "100", "B", TODAY));
        GrantApplication onLastDay = applicationRepository.save(application(programme, ApplicationStatus.DRAFT, "100", "C", TODAY.plusDays(7)));
        applicationRepository.save(application(programme, ApplicationStatus.DRAFT, "100", "D", TODAY.plusDays(8)));
        applicationRepository.save(application(programme, ApplicationStatus.DRAFT, "100", "E", null));
        flushAndClear();

        List<GrantApplication> found = applicationRepository.findWithInternalDeadlineBetween(PREPARING, TODAY, TODAY.plusDays(7));

        assertThat(found).extracting(GrantApplication::getId).containsExactly(onToday.getId(), onLastDay.getId());
    }

    @Test
    void upcomingInternalDeadlinesAreSortedAndOnlyContainRequestedStatuses() {
        FundingProgramme programme = saveProgramme("Call", ProgrammeStatus.OPEN, "EUR");
        GrantApplication later = applicationRepository.save(application(programme, ApplicationStatus.IN_REVIEW, "100", "A", TODAY.plusDays(5)));
        GrantApplication sooner = applicationRepository.save(application(programme, ApplicationStatus.DRAFT, "100", "B", TODAY.plusDays(2)));
        applicationRepository.save(application(programme, ApplicationStatus.SUBMITTED, "100", "C", TODAY.plusDays(1)));
        applicationRepository.save(application(programme, ApplicationStatus.WITHDRAWN, "100", "D", TODAY.plusDays(3)));
        flushAndClear();

        List<GrantApplication> found = applicationRepository.findWithInternalDeadlineBetween(PREPARING, TODAY, TODAY.plusDays(30));

        assertThat(found).extracting(GrantApplication::getId).containsExactly(sooner.getId(), later.getId());
    }

    @Test
    void searchCombinesFiltersAndMatchesOwnerIgnoringCase() {
        FundingProgramme first = saveProgramme("First", ProgrammeStatus.OPEN, "EUR");
        FundingProgramme second = saveProgramme("Second", ProgrammeStatus.OPEN, "EUR");
        GrantApplication wanted = saveApplication(first, ApplicationStatus.DRAFT, "100", "Alex Morgan");
        saveApplication(first, ApplicationStatus.IN_REVIEW, "100", "Alex Morgan");   // other status
        saveApplication(second, ApplicationStatus.DRAFT, "100", "Alex Morgan");      // other programme
        saveApplication(first, ApplicationStatus.DRAFT, "100", "Sam Rivera");        // other owner
        flushAndClear();

        Page<GrantApplication> result = applicationRepository.findAll(
                ApplicationSpecifications.withFilters(ApplicationStatus.DRAFT, first.getId(), "alex MORGAN"),
                PageRequest.of(0, 10, Sort.by("id")));

        assertThat(result.getContent()).extracting(GrantApplication::getId).containsExactly(wanted.getId());
    }

    @Test
    void searchWithoutFiltersIsPaged() {
        FundingProgramme programme = saveProgramme("Call", ProgrammeStatus.OPEN, "EUR");
        for (int i = 0; i < 5; i++) {
            saveApplication(programme, ApplicationStatus.DRAFT, "100", "Owner " + i);
        }
        flushAndClear();

        Page<GrantApplication> secondPage = applicationRepository.findAll(
                ApplicationSpecifications.withFilters(null, null, null), PageRequest.of(1, 2, Sort.by("id")));

        assertThat(secondPage.getContent()).hasSize(2);
        assertThat(secondPage.getTotalElements()).isEqualTo(5);
        assertThat(secondPage.getTotalPages()).isEqualTo(3);
        // The programme was loaded by the entity graph, so reading it needs no extra query.
        assertThat(entityManager.getEntityManagerFactory().getPersistenceUnitUtil()
                .isLoaded(secondPage.getContent().get(0), "programme")).isTrue();
    }

    @Test
    void knowsWhetherAProgrammeHasApplications() {
        FundingProgramme used = saveProgramme("Used", ProgrammeStatus.OPEN, "EUR");
        FundingProgramme unused = saveProgramme("Unused", ProgrammeStatus.OPEN, "EUR");
        saveApplication(used, ApplicationStatus.DRAFT, "100", "A");
        flushAndClear();

        assertThat(applicationRepository.existsByProgrammeId(used.getId())).isTrue();
        assertThat(applicationRepository.existsByProgrammeId(unused.getId())).isFalse();
    }

    @Test
    void countsApplicationsPerStatusInTheDatabase() {
        FundingProgramme programme = saveProgramme("Call", ProgrammeStatus.OPEN, "EUR");
        saveApplication(programme, ApplicationStatus.DRAFT, "100", "A");
        saveApplication(programme, ApplicationStatus.DRAFT, "100", "B");
        saveApplication(programme, ApplicationStatus.APPROVED, "100", "C");
        flushAndClear();

        List<GrantApplicationRepository.StatusCount> rows = applicationRepository.countByStatus();

        assertThat(rows).extracting(GrantApplicationRepository.StatusCount::getStatus,
                        GrantApplicationRepository.StatusCount::getTotal)
                .containsExactlyInAnyOrder(tuple(ApplicationStatus.DRAFT, 2L), tuple(ApplicationStatus.APPROVED, 1L));
    }

    @Test
    void sumsRequestedAndApprovedAmountsPerCurrency() {
        FundingProgramme euro = saveProgramme("Euro call", ProgrammeStatus.OPEN, "EUR");
        FundingProgramme dollar = saveProgramme("Dollar call", ProgrammeStatus.OPEN, "USD");
        saveApplication(euro, ApplicationStatus.DRAFT, "1000.50", "A");
        saveApplication(euro, ApplicationStatus.APPROVED, "2000.00", "B");
        saveApplication(euro, ApplicationStatus.WITHDRAWN, "9999.00", "C");   // not counted as requested
        saveApplication(dollar, ApplicationStatus.REJECTED, "500.00", "D");
        flushAndClear();

        List<GrantApplicationRepository.CurrencyTotals> rows = applicationRepository.sumAmountsByCurrency();

        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).getCurrency()).isEqualTo("EUR");
        assertThat(rows.get(0).getTotalRequested()).isEqualByComparingTo("3000.50");
        assertThat(rows.get(0).getTotalApproved()).isEqualByComparingTo("2000.00");
        assertThat(rows.get(1).getCurrency()).isEqualTo("USD");
        assertThat(rows.get(1).getTotalRequested()).isEqualByComparingTo("500.00");
        assertThat(rows.get(1).getTotalApproved()).isEqualByComparingTo("0");
    }
}
