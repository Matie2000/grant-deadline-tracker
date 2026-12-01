package dev.yefymovych.granttracker.dto;

import java.time.LocalDate;
import java.util.List;

public record UpcomingDeadlinesResponse(LocalDate today, int days, LocalDate until, List<DeadlineItem> items) {
}
