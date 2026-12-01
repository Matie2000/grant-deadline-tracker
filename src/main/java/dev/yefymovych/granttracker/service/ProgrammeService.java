package dev.yefymovych.granttracker.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.yefymovych.granttracker.domain.FundingProgramme;
import dev.yefymovych.granttracker.domain.ProgrammeStatus;
import dev.yefymovych.granttracker.dto.ProgrammeRequest;
import dev.yefymovych.granttracker.dto.ProgrammeResponse;
import dev.yefymovych.granttracker.exception.ConflictException;
import dev.yefymovych.granttracker.exception.NotFoundException;
import dev.yefymovych.granttracker.repository.FundingProgrammeRepository;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository;

@Service
@Transactional
public class ProgrammeService {

    private final FundingProgrammeRepository programmeRepository;
    private final GrantApplicationRepository applicationRepository;

    public ProgrammeService(FundingProgrammeRepository programmeRepository,
                            GrantApplicationRepository applicationRepository) {
        this.programmeRepository = programmeRepository;
        this.applicationRepository = applicationRepository;
    }

    @Transactional(readOnly = true)
    public List<ProgrammeResponse> list(ProgrammeStatus status) {
        List<FundingProgramme> programmes = status == null
                ? programmeRepository.findAllByOrderByApplicationDeadlineAscIdAsc()
                : programmeRepository.findByStatusOrderByApplicationDeadlineAscIdAsc(status);
        return programmes.stream().map(ProgrammeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProgrammeResponse get(Long id) {
        return ProgrammeResponse.from(findOrThrow(id));
    }

    public ProgrammeResponse create(ProgrammeRequest request) {
        ProgrammeStatus status = request.status() != null ? request.status() : ProgrammeStatus.OPEN;
        FundingProgramme programme = new FundingProgramme(request.name(), request.donor(), request.url(),
                request.maxAmount(), request.currency(), request.applicationDeadline(), status);
        return ProgrammeResponse.from(programmeRepository.save(programme));
    }

    public ProgrammeResponse update(Long id, ProgrammeRequest request) {
        FundingProgramme programme = findOrThrow(id);
        programme.setName(request.name());
        programme.setDonor(request.donor());
        programme.setUrl(request.url());
        programme.setMaxAmount(request.maxAmount());
        programme.setCurrency(request.currency());
        programme.setApplicationDeadline(request.applicationDeadline());
        if (request.status() != null) {
            programme.setStatus(request.status());
        }
        // No save() call needed: the entity is managed, so Hibernate writes the changes on commit.
        return ProgrammeResponse.from(programme);
    }

    public void delete(Long id) {
        FundingProgramme programme = findOrThrow(id);
        if (applicationRepository.existsByProgrammeId(id)) {
            throw new ConflictException("Programme " + id + " still has applications and cannot be deleted. "
                    + "Close it instead by setting its status to CLOSED.");
        }
        programmeRepository.delete(programme);
    }

    private FundingProgramme findOrThrow(Long id) {
        return programmeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Funding programme " + id + " not found"));
    }
}
