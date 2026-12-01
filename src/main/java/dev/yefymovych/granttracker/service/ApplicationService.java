package dev.yefymovych.granttracker.service;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.domain.FundingProgramme;
import dev.yefymovych.granttracker.domain.GrantApplication;
import dev.yefymovych.granttracker.domain.ProgrammeStatus;
import dev.yefymovych.granttracker.dto.ApplicationCreateRequest;
import dev.yefymovych.granttracker.dto.ApplicationResponse;
import dev.yefymovych.granttracker.dto.ApplicationUpdateRequest;
import dev.yefymovych.granttracker.dto.PageResponse;
import dev.yefymovych.granttracker.exception.ConflictException;
import dev.yefymovych.granttracker.exception.NotFoundException;
import dev.yefymovych.granttracker.repository.ApplicationSpecifications;
import dev.yefymovych.granttracker.repository.FundingProgrammeRepository;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository;

@Service
@Transactional
public class ApplicationService {

    private final GrantApplicationRepository applicationRepository;
    private final FundingProgrammeRepository programmeRepository;
    private final Clock clock;

    public ApplicationService(GrantApplicationRepository applicationRepository,
                              FundingProgrammeRepository programmeRepository,
                              Clock clock) {
        this.applicationRepository = applicationRepository;
        this.programmeRepository = programmeRepository;
        this.clock = clock;
    }

    public ApplicationResponse create(ApplicationCreateRequest request) {
        FundingProgramme programme = programmeRepository.findById(request.programmeId())
                .orElseThrow(() -> new NotFoundException("Funding programme " + request.programmeId() + " not found"));
        GrantApplication application = new GrantApplication(programme, request.title(), request.requestedAmount(),
                request.ownerName(), request.internalDeadline(), request.notes());
        return ApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public ApplicationResponse get(Long id) {
        return ApplicationResponse.from(findOrThrow(id));
    }

    public ApplicationResponse update(Long id, ApplicationUpdateRequest request) {
        GrantApplication application = findOrThrow(id);
        if (application.getStatus().isFinal()) {
            throw new ConflictException("Application " + id + " is " + application.getStatus()
                    + " and can no longer be edited");
        }
        application.setTitle(request.title());
        application.setRequestedAmount(request.requestedAmount());
        application.setOwnerName(request.ownerName());
        application.setInternalDeadline(request.internalDeadline());
        application.setNotes(request.notes());
        return ApplicationResponse.from(application);
    }

    /** Every filter is optional. Results are ordered by id so that paging is stable. */
    @Transactional(readOnly = true)
    public PageResponse<ApplicationResponse> search(ApplicationStatus status, Long programmeId, String owner,
                                                    int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id"));
        Page<GrantApplication> result = applicationRepository.findAll(
                ApplicationSpecifications.withFilters(status, programmeId, owner), pageable);
        return PageResponse.from(result.map(ApplicationResponse::from));
    }

    /**
     * Moves an application to a new status. Two rules are checked, in this order:
     * 1) the workflow allows the move, 2) a submission happens before the programme deadline
     * and while the programme is still open. Withdrawing is always allowed from a non-final
     * state, even after the deadline.
     */
    public ApplicationResponse transition(Long id, ApplicationStatus target) {
        GrantApplication application = findOrThrow(id);
        ApplicationStatus current = application.getStatus();

        if (!current.canTransitionTo(target)) {
            String allowed = current.isFinal() ? "none, it is a final status" : current.allowedTargets().toString();
            throw new ConflictException("Illegal status transition " + current + " -> " + target
                    + ". Allowed from " + current + ": " + allowed);
        }
        if (target == ApplicationStatus.SUBMITTED) {
            checkProgrammeAcceptsSubmissions(application.getProgramme());
            application.setSubmittedAt(clock.instant());
        }
        application.setStatus(target);
        return ApplicationResponse.from(application);
    }

    /** The deadline day itself is still allowed: "deadline" means the last day to submit. */
    private void checkProgrammeAcceptsSubmissions(FundingProgramme programme) {
        if (programme.getStatus() == ProgrammeStatus.CLOSED) {
            throw new ConflictException("Programme '" + programme.getName() + "' is CLOSED, "
                    + "applications can no longer be submitted");
        }
        LocalDate today = LocalDate.now(clock);
        if (today.isAfter(programme.getApplicationDeadline())) {
            throw new ConflictException("The deadline of programme '" + programme.getName() + "' was "
                    + programme.getApplicationDeadline() + ", applications can no longer be submitted");
        }
    }

    private GrantApplication findOrThrow(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Application " + id + " not found"));
    }
}
