package dev.yefymovych.granttracker.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class ApplicationStatusTest {

    @ParameterizedTest(name = "{0} -> {1} is allowed")
    @CsvSource({
            "DRAFT, IN_REVIEW",
            "DRAFT, WITHDRAWN",
            "IN_REVIEW, SUBMITTED",
            "IN_REVIEW, WITHDRAWN",
            "SUBMITTED, APPROVED",
            "SUBMITTED, REJECTED",
            "SUBMITTED, WITHDRAWN"
    })
    void allowsTheTransitionsOfTheWorkflow(ApplicationStatus from, ApplicationStatus to) {
        assertThat(from.canTransitionTo(to)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} is rejected")
    @CsvSource({
            "DRAFT, SUBMITTED",      // review cannot be skipped
            "IN_REVIEW, DRAFT",      // no going back
            "APPROVED, WITHDRAWN",   // final states cannot be left
            "WITHDRAWN, DRAFT",
            "DRAFT, DRAFT"           // staying put is not a transition either
    })
    void rejectsEverythingElse(ApplicationStatus from, ApplicationStatus to) {
        assertThat(from.canTransitionTo(to)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(names = {"APPROVED", "REJECTED", "WITHDRAWN"})
    void finalStatusesHaveNoWayOut(ApplicationStatus status) {
        assertThat(status.isFinal()).isTrue();
        assertThat(status.allowedTargets()).isEmpty();
    }

    @Test
    void everyNonFinalStatusCanBeWithdrawn() {
        Arrays.stream(ApplicationStatus.values())
                .filter(status -> !status.isFinal())
                .forEach(status -> assertThat(status.canTransitionTo(ApplicationStatus.WITHDRAWN))
                        .as("%s -> WITHDRAWN", status).isTrue());
    }
}
