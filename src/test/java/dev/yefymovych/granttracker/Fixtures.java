package dev.yefymovych.granttracker;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.springframework.test.util.ReflectionTestUtils;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import dev.yefymovych.granttracker.domain.FundingProgramme;
import dev.yefymovych.granttracker.domain.GrantApplication;
import dev.yefymovych.granttracker.domain.ProgrammeStatus;

/** Small helpers that build entities for tests, so each test only states what matters to it. */
public final class Fixtures {

    /** "Today" in all clock-based tests is Monday 15 June 2026. */
    public static final LocalDate TODAY = LocalDate.of(2026, 6, 15);
    public static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-06-15T10:00:00Z"), ZoneOffset.UTC);

    private Fixtures() {
    }

    public static FundingProgramme programme(String name, LocalDate deadline, ProgrammeStatus status, String currency) {
        return new FundingProgramme(name, "Test Donor", "https://example.org/" + name.toLowerCase().replace(' ', '-'),
                new BigDecimal("100000.00"), currency, deadline, status);
    }

    public static FundingProgramme openProgramme(LocalDate deadline) {
        return programme("Test Programme", deadline, ProgrammeStatus.OPEN, "EUR");
    }

    public static GrantApplication application(FundingProgramme programme, ApplicationStatus status,
                                               String amount, String owner, LocalDate internalDeadline) {
        GrantApplication application = new GrantApplication(programme, "Application by " + owner, new BigDecimal(amount),
                owner, internalDeadline, null);
        application.setStatus(status);
        return application;
    }

    /** Entities get their id from the database; unit tests without a database set it by hand. */
    public static <T> T withId(T entity, long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}
