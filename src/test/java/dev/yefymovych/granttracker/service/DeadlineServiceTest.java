package dev.yefymovych.granttracker.service;

import static dev.yefymovych.granttracker.Fixtures.FIXED_CLOCK;
import static dev.yefymovych.granttracker.Fixtures.TODAY;
import static dev.yefymovych.granttracker.Fixtures.withId;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import dev.yefymovych.granttracker.Fixtures;
import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.domain.FundingProgramme;
import dev.yefymovych.granttracker.domain.GrantApplication;
import dev.yefymovych.granttracker.domain.ProgrammeStatus;
import dev.yefymovych.granttracker.dto.DeadlineItem;
import dev.yefymovych.granttracker.dto.UpcomingDeadlinesResponse;
import dev.yefymovych.granttracker.repository.FundingProgrammeRepository;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository;

@ExtendWith(MockitoExtension.class)
class DeadlineServiceTest {

    @Mock
    private FundingProgrammeRepository programmeRepository;
    @Mock
    private GrantApplicationRepository applicationRepository;

    private DeadlineService service;

    @BeforeEach
    void setUp() {
        service = new DeadlineService(programmeRepository, applicationRepository, FIXED_CLOCK);
    }

    @Test
    void mergesProgrammesAndApplicationsSortedByDateWithDaysRemaining() {
        FundingProgramme programme = withId(Fixtures.openProgramme(TODAY.plusDays(5)), 1L);
        GrantApplication early = withId(Fixtures.application(programme, ApplicationStatus.DRAFT, "100", "Alex", TODAY.plusDays(2)), 10L);
        GrantApplication sameDay = withId(Fixtures.application(programme, ApplicationStatus.IN_REVIEW, "100", "Sam", TODAY.plusDays(5)), 11L);
        when(programmeRepository.findByStatusAndApplicationDeadlineBetweenOrderByApplicationDeadlineAscIdAsc(any(), any(), any()))
                .thenReturn(List.of(programme));
        when(applicationRepository.findWithInternalDeadlineBetween(any(), any(), any()))
                .thenReturn(List.of(early, sameDay));

        UpcomingDeadlinesResponse response = service.upcoming(14);

        assertThat(response.today()).isEqualTo(TODAY);
        assertThat(response.until()).isEqualTo(TODAY.plusDays(14));
        assertThat(response.items())
                .extracting(DeadlineItem::type, DeadlineItem::id, DeadlineItem::daysRemaining)
                .containsExactly(
                        tuple(DeadlineItem.Type.APPLICATION, 10L, 2L),
                        // two items on the same day: the programme comes before the application
                        tuple(DeadlineItem.Type.PROGRAMME, 1L, 5L),
                        tuple(DeadlineItem.Type.APPLICATION, 11L, 5L));
    }

    @Test
    void asksTheRepositoriesOnlyForOpenProgrammesAndApplicationsStillBeingPrepared() {
        service.upcoming(10);

        verify(programmeRepository).findByStatusAndApplicationDeadlineBetweenOrderByApplicationDeadlineAscIdAsc(
                ProgrammeStatus.OPEN, TODAY, TODAY.plusDays(10));
        verify(applicationRepository).findWithInternalDeadlineBetween(
                eq(EnumSet.of(ApplicationStatus.DRAFT, ApplicationStatus.IN_REVIEW)), eq(TODAY), eq(TODAY.plusDays(10)));
    }
}
