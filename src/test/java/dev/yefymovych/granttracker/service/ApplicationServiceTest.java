package dev.yefymovych.granttracker.service;

import static dev.yefymovych.granttracker.Fixtures.FIXED_CLOCK;
import static dev.yefymovych.granttracker.Fixtures.TODAY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;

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
import dev.yefymovych.granttracker.dto.ApplicationCreateRequest;
import dev.yefymovych.granttracker.dto.ApplicationResponse;
import dev.yefymovych.granttracker.dto.ApplicationUpdateRequest;
import dev.yefymovych.granttracker.exception.ConflictException;
import dev.yefymovych.granttracker.exception.NotFoundException;
import dev.yefymovych.granttracker.repository.FundingProgrammeRepository;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository;

/** Business rules of the application workflow, tested with mocked repositories and a fixed clock (today = 2026-06-15). */
@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private GrantApplicationRepository applicationRepository;
    @Mock
    private FundingProgrammeRepository programmeRepository;

    private ApplicationService service;

    @BeforeEach
    void setUp() {
        service = new ApplicationService(applicationRepository, programmeRepository, FIXED_CLOCK);
    }

    private GrantApplication stored(FundingProgramme programme, ApplicationStatus status) {
        GrantApplication application = Fixtures.application(programme, status, "5000.00", "Alex", null);
        when(applicationRepository.findById(1L)).thenReturn(Optional.of(application));
        return application;
    }

    @Test
    void movesDraftToInReview() {
        GrantApplication application = stored(Fixtures.openProgramme(TODAY.plusDays(10)), ApplicationStatus.DRAFT);

        ApplicationResponse response = service.transition(1L, ApplicationStatus.IN_REVIEW);

        assertThat(response.status()).isEqualTo(ApplicationStatus.IN_REVIEW);
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.IN_REVIEW);
        assertThat(application.getSubmittedAt()).isNull();
    }

    @Test
    void illegalTransitionIsRejectedAndNamesTheAllowedTargets() {
        GrantApplication application = stored(Fixtures.openProgramme(TODAY.plusDays(10)), ApplicationStatus.DRAFT);

        assertThatThrownBy(() -> service.transition(1L, ApplicationStatus.APPROVED))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("DRAFT -> APPROVED")
                .hasMessageContaining("IN_REVIEW");
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.DRAFT);
    }

    @Test
    void finalStatusCannotBeLeft() {
        stored(Fixtures.openProgramme(TODAY.plusDays(10)), ApplicationStatus.APPROVED);

        assertThatThrownBy(() -> service.transition(1L, ApplicationStatus.WITHDRAWN))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("final status");
    }

    @Test
    void submittingBeforeTheDeadlineStampsSubmittedAtFromTheClock() {
        GrantApplication application = stored(Fixtures.openProgramme(TODAY.plusDays(1)), ApplicationStatus.IN_REVIEW);

        service.transition(1L, ApplicationStatus.SUBMITTED);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
        assertThat(application.getSubmittedAt()).isEqualTo(FIXED_CLOCK.instant());
    }

    @Test
    void submittingOnTheDeadlineDayIsStillAllowed() {
        GrantApplication application = stored(Fixtures.openProgramme(TODAY), ApplicationStatus.IN_REVIEW);

        service.transition(1L, ApplicationStatus.SUBMITTED);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.SUBMITTED);
    }

    @Test
    void submittingAfterTheDeadlineIsRejected() {
        GrantApplication application = stored(Fixtures.openProgramme(TODAY.minusDays(1)), ApplicationStatus.IN_REVIEW);

        assertThatThrownBy(() -> service.transition(1L, ApplicationStatus.SUBMITTED))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("deadline")
                .hasMessageContaining(TODAY.minusDays(1).toString());
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.IN_REVIEW);
        assertThat(application.getSubmittedAt()).isNull();
    }

    @Test
    void submittingToAClosedProgrammeIsRejectedEvenBeforeTheDeadline() {
        FundingProgramme closed = Fixtures.programme("Closed Call", TODAY.plusDays(30), ProgrammeStatus.CLOSED, "EUR");
        stored(closed, ApplicationStatus.IN_REVIEW);

        assertThatThrownBy(() -> service.transition(1L, ApplicationStatus.SUBMITTED))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("CLOSED");
    }

    @Test
    void withdrawingAfterTheDeadlineIsAllowed() {
        GrantApplication application = stored(Fixtures.openProgramme(TODAY.minusDays(30)), ApplicationStatus.IN_REVIEW);

        service.transition(1L, ApplicationStatus.WITHDRAWN);

        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.WITHDRAWN);
    }

    @Test
    void creatingForAnUnknownProgrammeIsNotFound() {
        when(programmeRepository.findById(99L)).thenReturn(Optional.empty());
        ApplicationCreateRequest request = new ApplicationCreateRequest(99L, "Title", new BigDecimal("100"), "Alex", null, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("99");
        verify(applicationRepository, never()).save(any());
    }

    @Test
    void newApplicationsStartAsDraft() {
        FundingProgramme programme = Fixtures.openProgramme(TODAY.plusDays(10));
        when(programmeRepository.findById(5L)).thenReturn(Optional.of(programme));
        when(applicationRepository.save(any(GrantApplication.class))).thenAnswer(call -> call.getArgument(0));
        ApplicationCreateRequest request = new ApplicationCreateRequest(5L, "Title", new BigDecimal("100"), "Alex", null, "note");

        ApplicationResponse response = service.create(request);

        assertThat(response.status()).isEqualTo(ApplicationStatus.DRAFT);
        assertThat(response.currency()).isEqualTo("EUR");
        assertThat(response.notes()).isEqualTo("note");
    }

    @Test
    void finishedApplicationsCannotBeEdited() {
        stored(Fixtures.openProgramme(TODAY.plusDays(10)), ApplicationStatus.REJECTED);
        ApplicationUpdateRequest request = new ApplicationUpdateRequest("New", new BigDecimal("1"), "Sam", null, null);

        assertThatThrownBy(() -> service.update(1L, request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("REJECTED");
    }

    @Test
    void updateChangesTheEditableFieldsButNotTheStatus() {
        GrantApplication application = stored(Fixtures.openProgramme(TODAY.plusDays(10)), ApplicationStatus.IN_REVIEW);
        ApplicationUpdateRequest request = new ApplicationUpdateRequest("New title", new BigDecimal("7000.50"), "Sam", TODAY.plusDays(3), "n");

        service.update(1L, request);

        assertThat(application.getTitle()).isEqualTo("New title");
        assertThat(application.getRequestedAmount()).isEqualByComparingTo("7000.50");
        assertThat(application.getOwnerName()).isEqualTo("Sam");
        assertThat(application.getInternalDeadline()).isEqualTo(TODAY.plusDays(3));
        assertThat(application.getStatus()).isEqualTo(ApplicationStatus.IN_REVIEW);
    }
}
