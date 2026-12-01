package dev.yefymovych.granttracker.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.domain.FundingProgramme;
import dev.yefymovych.granttracker.domain.GrantApplication;
import dev.yefymovych.granttracker.domain.ProgrammeStatus;
import dev.yefymovych.granttracker.dto.DeadlineItem;
import dev.yefymovych.granttracker.dto.UpcomingDeadlinesResponse;
import dev.yefymovych.granttracker.repository.FundingProgrammeRepository;
import dev.yefymovych.granttracker.repository.GrantApplicationRepository;

@Service
@Transactional(readOnly = true)
public class DeadlineService {

    /** Only work that is still being prepared has a meaningful internal deadline. */
    private static final EnumSet<ApplicationStatus> PREPARING = EnumSet.of(ApplicationStatus.DRAFT, ApplicationStatus.IN_REVIEW);

    private final FundingProgrammeRepository programmeRepository;
    private final GrantApplicationRepository applicationRepository;
    private final Clock clock;

    public DeadlineService(FundingProgrammeRepository programmeRepository,
                           GrantApplicationRepository applicationRepository,
                           Clock clock) {
        this.programmeRepository = programmeRepository;
        this.applicationRepository = applicationRepository;
        this.clock = clock;
    }

    /**
     * Deadlines from today up to and including today + days, programmes and applications
     * mixed in one list sorted by date (ties: programmes first, then by id).
     */
    public UpcomingDeadlinesResponse upcoming(int days) {
        LocalDate today = LocalDate.now(clock);
        LocalDate until = today.plusDays(days);

        List<DeadlineItem> items = new ArrayList<>();
        for (FundingProgramme p : programmeRepository
                .findByStatusAndApplicationDeadlineBetweenOrderByApplicationDeadlineAscIdAsc(ProgrammeStatus.OPEN, today, until)) {
            items.add(new DeadlineItem(DeadlineItem.Type.PROGRAMME, p.getId(), p.getName(),
                    p.getApplicationDeadline(), daysBetween(today, p.getApplicationDeadline()), p.getId()));
        }
        for (GrantApplication a : applicationRepository.findWithInternalDeadlineBetween(PREPARING, today, until)) {
            items.add(new DeadlineItem(DeadlineItem.Type.APPLICATION, a.getId(), a.getTitle(),
                    a.getInternalDeadline(), daysBetween(today, a.getInternalDeadline()), a.getProgramme().getId()));
        }
        items.sort(Comparator.comparing(DeadlineItem::deadline)
                .thenComparing(DeadlineItem::type)
                .thenComparing(DeadlineItem::id));
        return new UpcomingDeadlinesResponse(today, days, until, items);
    }

    private static long daysBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to);
    }
}
