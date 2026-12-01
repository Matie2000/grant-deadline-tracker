package dev.yefymovych.granttracker.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import dev.yefymovych.granttracker.dto.UpcomingDeadlinesResponse;
import dev.yefymovych.granttracker.service.DeadlineService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@RequestMapping("/api/deadlines")
public class DeadlineController {

    private final DeadlineService deadlineService;

    public DeadlineController(DeadlineService deadlineService) {
        this.deadlineService = deadlineService;
    }

    @GetMapping("/upcoming")
    public UpcomingDeadlinesResponse upcoming(@RequestParam(defaultValue = "30") @Min(1) @Max(365) int days) {
        return deadlineService.upcoming(days);
    }
}
