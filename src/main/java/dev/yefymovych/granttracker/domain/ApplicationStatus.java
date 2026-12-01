package dev.yefymovych.granttracker.domain;

import java.util.EnumSet;
import java.util.Set;

/**
 * Life cycle of a grant application:
 * DRAFT -> IN_REVIEW -> SUBMITTED -> APPROVED or REJECTED, and WITHDRAWN from any
 * state that is not final. The rules live in the enum itself so they can be unit tested
 * without Spring or a database.
 */
public enum ApplicationStatus {
    DRAFT,
    IN_REVIEW,
    SUBMITTED,
    APPROVED,
    REJECTED,
    WITHDRAWN;

    public Set<ApplicationStatus> allowedTargets() {
        return switch (this) {
            case DRAFT -> EnumSet.of(IN_REVIEW, WITHDRAWN);
            case IN_REVIEW -> EnumSet.of(SUBMITTED, WITHDRAWN);
            case SUBMITTED -> EnumSet.of(APPROVED, REJECTED, WITHDRAWN);
            case APPROVED, REJECTED, WITHDRAWN -> EnumSet.noneOf(ApplicationStatus.class);
        };
    }

    public boolean canTransitionTo(ApplicationStatus target) {
        return allowedTargets().contains(target);
    }

    /** A final status has no outgoing transitions. */
    public boolean isFinal() {
        return allowedTargets().isEmpty();
    }
}
