package dev.yefymovych.granttracker.dto;

import java.time.LocalDate;

/**
 * One entry of the upcoming-deadlines list. For a PROGRAMME the date is the donor's
 * application deadline, for an APPLICATION it is our own internal deadline.
 */
public record DeadlineItem(
        Type type,
        Long id,
        String title,
        LocalDate deadline,
        long daysRemaining,
        Long programmeId) {

    public enum Type {
        PROGRAMME,
        APPLICATION
    }
}
