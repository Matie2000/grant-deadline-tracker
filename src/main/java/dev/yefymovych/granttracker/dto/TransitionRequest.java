package dev.yefymovych.granttracker.dto;

import dev.yefymovych.granttracker.domain.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

/** Body of POST /api/applications/{id}/transitions. */
public record TransitionRequest(@NotNull ApplicationStatus targetStatus) {
}
