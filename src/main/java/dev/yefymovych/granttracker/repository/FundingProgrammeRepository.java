package dev.yefymovych.granttracker.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import dev.yefymovych.granttracker.domain.FundingProgramme;
import dev.yefymovych.granttracker.domain.ProgrammeStatus;

public interface FundingProgrammeRepository extends JpaRepository<FundingProgramme, Long> {

    List<FundingProgramme> findByStatusOrderByApplicationDeadlineAscIdAsc(ProgrammeStatus status);

    List<FundingProgramme> findAllByOrderByApplicationDeadlineAscIdAsc();

    /** Programmes in the given status whose deadline falls in [from, to], both ends included. */
    List<FundingProgramme> findByStatusAndApplicationDeadlineBetweenOrderByApplicationDeadlineAscIdAsc(
            ProgrammeStatus status, LocalDate from, LocalDate to);
}
