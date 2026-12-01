package dev.yefymovych.granttracker.repository;

import static dev.yefymovych.granttracker.Fixtures.TODAY;
import static dev.yefymovych.granttracker.Fixtures.programme;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import dev.yefymovych.granttracker.domain.FundingProgramme;
import dev.yefymovych.granttracker.domain.ProgrammeStatus;

@DataJpaTest(properties = "spring.datasource.url=jdbc:h2:mem:programme-repository-test;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH", showSql = false)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class FundingProgrammeRepositoryTest {

    @Autowired
    private FundingProgrammeRepository repository;

    @Test
    void upcomingDeadlinesAreOpenProgrammesInTheWindowSortedByDate() {
        repository.save(programme("Yesterday", TODAY.minusDays(1), ProgrammeStatus.OPEN, "EUR"));
        FundingProgramme last = repository.save(programme("Last day", TODAY.plusDays(10), ProgrammeStatus.OPEN, "EUR"));
        FundingProgramme first = repository.save(programme("Today", TODAY, ProgrammeStatus.OPEN, "EUR"));
        repository.save(programme("Closed but in window", TODAY.plusDays(3), ProgrammeStatus.CLOSED, "EUR"));
        repository.save(programme("Too late", TODAY.plusDays(11), ProgrammeStatus.OPEN, "EUR"));

        List<FundingProgramme> found = repository
                .findByStatusAndApplicationDeadlineBetweenOrderByApplicationDeadlineAscIdAsc(
                        ProgrammeStatus.OPEN, TODAY, TODAY.plusDays(10));

        assertThat(found).extracting(FundingProgramme::getId).containsExactly(first.getId(), last.getId());
    }

    @Test
    void listsByStatusOrderedByDeadline() {
        FundingProgramme later = repository.save(programme("Later", TODAY.plusDays(20), ProgrammeStatus.OPEN, "EUR"));
        FundingProgramme sooner = repository.save(programme("Sooner", TODAY.plusDays(2), ProgrammeStatus.OPEN, "EUR"));
        repository.save(programme("Closed", TODAY.plusDays(1), ProgrammeStatus.CLOSED, "EUR"));

        assertThat(repository.findByStatusOrderByApplicationDeadlineAscIdAsc(ProgrammeStatus.OPEN))
                .extracting(FundingProgramme::getId).containsExactly(sooner.getId(), later.getId());
    }
}
